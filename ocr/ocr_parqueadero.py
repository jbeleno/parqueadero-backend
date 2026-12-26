"""Lee una placa colombiana de carro (ABC123) en el recorte de una imagen: tres lecturas con PaddleOCR y gana la más votada."""
import re
import tempfile
from collections import Counter
from pathlib import Path
from typing import List, Optional, Tuple

import cv2
import numpy as np


class ParqueaderoOCR:
    PLATE_REGEX = re.compile(r"([A-Z]{3})\s*[\.\-·]?\s*(\d{3})")
    PLATE_LOOSE_REGEX = re.compile(r"([A-Z0]{3})\s*[\.\-·]?\s*(\d{3})")

    def __init__(self, lang: str = "en"):
        from paddleocr import PaddleOCR
        # Con mkldnn algunas CPU fallan: «ConvertPirAttribute2RuntimeAttribute not support»
        self.ocr = PaddleOCR(use_textline_orientation=True, lang=lang, enable_mkldnn=False)

    def read_with_confidence(self, img: np.ndarray) -> Tuple[Optional[str], float]:
        """La placa y qué parte de las lecturas válidas coincidió en ella."""
        readings = self._read_with_voting(img)
        if not readings:
            return None, 0.0
        most_common, count = Counter(readings).most_common(1)[0]
        return most_common, count / len(readings)

    def _read_with_voting(self, img: np.ndarray) -> List[str]:
        variants = self._preprocess_variants(img)
        readings = []
        for variant in variants:
            with tempfile.NamedTemporaryFile(suffix=".jpg", delete=False) as f:
                cv2.imwrite(f.name, variant)
                try:
                    result = self.ocr.predict(f.name)
                finally:
                    Path(f.name).unlink(missing_ok=True)
            text = self._parse_result(result)
            plate = self._extract_plate(text)
            if plate:
                readings.append(plate)
        return readings

    @staticmethod
    def _preprocess_variants(img: np.ndarray) -> List[np.ndarray]:
        return [
            img,
            cv2.convertScaleAbs(img, alpha=1.15, beta=10),
            cv2.bilateralFilter(img, 9, 75, 75),
        ]

    @staticmethod
    def _parse_result(result) -> str:
        if not result:
            return ""
        r = result[0]
        if isinstance(r, dict):
            return " ".join(r.get("rec_texts", []))
        return ""

    @classmethod
    def _extract_plate(cls, text: str) -> str:
        if not text:
            return ""
        upper = text.upper().replace("-", "").replace("·", "").replace(".", "")
        m = cls.PLATE_REGEX.search(upper)
        if m:
            return m.group(1) + m.group(2)
        # A veces lee como cero la Q o la O
        m = cls.PLATE_LOOSE_REGEX.search(upper)
        if m:
            letters = m.group(1).replace("0", "O")
            if re.fullmatch(r"[A-Z]{3}", letters):
                return letters + m.group(2)
        return ""
