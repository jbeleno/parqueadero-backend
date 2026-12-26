"""Lector de placas para parqueaderos-api: recibe el frame de una cámara y devuelve las placas que ve.

Una placa que esa cámara ya leyó hace poco no se repite: va en `skipped_cooldown`.

Variables de entorno:
  COOLDOWN_SECONDS (30)                cuánto se recuerda una placa por cámara
  YOLO_MODEL_PATH  (yolo11n_placas.pt)
  DETECTOR_CONF    (0.25)              confianza mínima para dar algo por placa
  MIN_VOTING_CONF  (0.66)              qué parte de las lecturas tiene que coincidir
"""
import os

# Sin esto PaddleOCR 3 falla en algunas CPU. Se lee al importarlo, así que va antes.
os.environ.setdefault("FLAGS_enable_pir_in_executor", "false")
os.environ.setdefault("FLAGS_enable_pir_api", "false")
os.environ.setdefault("FLAGS_use_mkldnn", "false")

import logging
import threading
import time
from typing import List

import cv2
import numpy as np
from fastapi import FastAPI, Form, HTTPException, UploadFile, File
from pydantic import BaseModel
from ultralytics import YOLO

from ocr_parqueadero import ParqueaderoOCR

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
log = logging.getLogger("ocr-sidecar")

COOLDOWN_SECONDS = int(os.getenv("COOLDOWN_SECONDS", "30"))
YOLO_MODEL_PATH = os.getenv("YOLO_MODEL_PATH", "yolo11n_placas.pt")
DETECTOR_CONF = float(os.getenv("DETECTOR_CONF", "0.25"))
MIN_VOTING_CONF = float(os.getenv("MIN_VOTING_CONF", "0.66"))

app = FastAPI(title="OCR Sidecar")

log.info("Cargando YOLO desde %s ...", YOLO_MODEL_PATH)
detector = YOLO(YOLO_MODEL_PATH)
log.info("Cargando PaddleOCR ...")
ocr = ParqueaderoOCR()
log.info("Listo. Cooldown=%ds, det_conf=%s, voting_conf=%s",
         COOLDOWN_SECONDS, DETECTOR_CONF, MIN_VOTING_CONF)

# Los modelos no admiten dos lecturas a la vez.
_un_frame_cada_vez = threading.Lock()

# (camara_id, placa) -> cuándo se leyó
_cooldown: dict[tuple[int, str], float] = {}


def _is_in_cooldown(camara_id: int, placa: str) -> bool:
    last = _cooldown.get((camara_id, placa))
    return last is not None and time.monotonic() - last < COOLDOWN_SECONDS


def _mark_seen(camara_id: int, placa: str) -> None:
    now = time.monotonic()
    _cooldown[(camara_id, placa)] = now
    if len(_cooldown) > 5000:
        for vieja in [k for k, v in _cooldown.items() if now - v > COOLDOWN_SECONDS]:
            del _cooldown[vieja]


class PlacaDetectada(BaseModel):
    placa: str
    confianza: float
    bbox: List[int]   # [x1, y1, x2, y2]
    skipped_cooldown: bool = False


class ReadPlateResponse(BaseModel):
    placas: List[PlacaDetectada]
    skipped_cooldown: List[str]


def _leer(camara_id: int, img: np.ndarray) -> ReadPlateResponse:
    results = detector.predict(img, conf=DETECTOR_CONF, verbose=False)
    boxes = results[0].boxes.xyxy.cpu().numpy() if results and results[0].boxes is not None else []
    respuesta = ReadPlateResponse(placas=[], skipped_cooldown=[])
    for box in boxes:
        x1, y1, x2, y2 = map(int, box)
        crop = img[y1:y2, x1:x2]
        if crop.size == 0:
            continue
        placa, conf = ocr.read_with_confidence(crop)
        if not placa or conf < MIN_VOTING_CONF:
            continue
        if _is_in_cooldown(camara_id, placa):
            respuesta.skipped_cooldown.append(placa)
            continue
        _mark_seen(camara_id, placa)
        respuesta.placas.append(PlacaDetectada(placa=placa, confianza=float(conf), bbox=[x1, y1, x2, y2]))
    return respuesta


@app.get("/health")
def health():
    return {"status": "ok", "cooldown_seconds": COOLDOWN_SECONDS}


@app.post("/read-plate", response_model=ReadPlateResponse)
def read_plate(
    camara_id: int = Form(...),
    file: UploadFile = File(...),
):
    try:
        raw = file.file.read()
        if not raw:
            raise HTTPException(status_code=400, detail="archivo vacio")
        arr = np.frombuffer(raw, dtype=np.uint8)
        img = cv2.imdecode(arr, cv2.IMREAD_COLOR)
        if img is None:
            raise HTTPException(status_code=400, detail="imagen invalida")

        with _un_frame_cada_vez:
            respuesta = _leer(camara_id, img)
        log.info("camara=%d placas=%d skipped=%d", camara_id, len(respuesta.placas), len(respuesta.skipped_cooldown))
        return respuesta

    except HTTPException:
        raise
    except Exception as e:
        log.exception("Error procesando frame")
        raise HTTPException(status_code=500, detail=str(e)) from e
