"""El servicio sin los modelos: qué hace con lo que leen."""
import sys
import threading
import time
from types import SimpleNamespace
from unittest.mock import MagicMock

import cv2
import numpy as np
import pytest

sys.modules["ultralytics"] = MagicMock()
sys.modules["paddleocr"] = MagicMock()

from fastapi.testclient import TestClient  # noqa: E402

import app as servicio  # noqa: E402
from ocr_parqueadero import ParqueaderoOCR  # noqa: E402

FRAME = cv2.imencode(".jpg", np.zeros((100, 200, 3), np.uint8))[1].tobytes()


@pytest.fixture
def cliente(monkeypatch):
    caja = MagicMock()
    caja.xyxy.cpu().numpy.return_value = np.array([[10, 10, 90, 40]])
    monkeypatch.setattr(servicio, "detector", MagicMock(predict=lambda *a, **k: [SimpleNamespace(boxes=caja)]))
    monkeypatch.setattr(servicio, "ocr", MagicMock(read_with_confidence=lambda recorte: ("ABC123", 1.0)))
    servicio._cooldown.clear()
    return TestClient(servicio.app)


def leer(cliente, camara=1, contenido=FRAME):
    return cliente.post("/read-plate", data={"camara_id": camara}, files={"file": ("f.jpg", contenido, "image/jpeg")})


def test_la_misma_camara_no_repite_una_placa_y_otra_si(cliente):
    assert leer(cliente).json()["placas"][0]["placa"] == "ABC123"
    assert leer(cliente).json() == {"placas": [], "skipped_cooldown": ["ABC123"]}
    assert len(leer(cliente, camara=2).json()["placas"]) == 1


def test_lo_que_no_es_una_imagen_es_culpa_de_quien_pregunta(cliente):
    assert leer(cliente, contenido=b"no soy una imagen").status_code == 400


def test_responde_mientras_lee_otro_frame(cliente, monkeypatch):
    leyendo, soltar = threading.Event(), threading.Event()

    def lento(recorte):
        leyendo.set()
        soltar.wait(5)
        return "ABC123", 1.0

    monkeypatch.setattr(servicio, "ocr", MagicMock(read_with_confidence=lento))
    with cliente:
        frame = threading.Thread(target=leer, args=(cliente,))
        frame.start()
        assert leyendo.wait(5)
        antes = time.monotonic()
        assert cliente.get("/health").status_code == 200
        tardo = time.monotonic() - antes
        soltar.set()
        frame.join()
    assert tardo < 2


@pytest.mark.parametrize("texto, placa", [
    ("KJV 807 NEIVA", "KJV807"), ("abc-123", "ABC123"), ("0BC123", "OBC123"), ("BOGOTA", ""), ("", ""),
])
def test_saca_la_placa_del_texto(texto, placa):
    assert ParqueaderoOCR._extract_plate(texto) == placa
