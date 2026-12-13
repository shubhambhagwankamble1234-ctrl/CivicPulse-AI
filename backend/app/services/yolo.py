
import os
from functools import lru_cache

import cv2
import numpy as np
import onnxruntime as ort


MODEL_PATH = os.path.abspath(
    os.path.join(
        os.path.dirname(__file__),
        "../../../ml/models/best.onnx"
    )
)

CLASS_NAMES = [
    "pothole",
    "longitudinal_crack",
    "transverse_crack",
    "alligator_crack",
    "garbage"
]

CATEGORY_MAP = {
    "pothole": "pothole",
    "longitudinal_crack": "road_damage",
    "transverse_crack": "road_damage",
    "alligator_crack": "road_damage",
    "garbage": "garbage"
}

INPUT_SIZE = 640
CONFIDENCE_THRESHOLD = 0.25
IOU_THRESHOLD = 0.45


@lru_cache(maxsize=1)
def get_model():
    if not os.path.exists(MODEL_PATH):
        raise FileNotFoundError("ONNX model file not found")

    return ort.InferenceSession(
        MODEL_PATH,
        providers=["CPUExecutionProvider"]
    )


def preprocess_image(image_bytes):
    image_array = np.frombuffer(image_bytes, dtype=np.uint8)
    image = cv2.imdecode(image_array, cv2.IMREAD_COLOR)

    if image is None:
        raise ValueError("Invalid image")

    original_height, original_width = image.shape[:2]

    scale = min(
        INPUT_SIZE / original_width,
        INPUT_SIZE / original_height
    )

    new_width = int(round(original_width * scale))
    new_height = int(round(original_height * scale))

    resized = cv2.resize(
        image,
        (new_width, new_height),
        interpolation=cv2.INTER_LINEAR
    )

    canvas = np.full(
        (INPUT_SIZE, INPUT_SIZE, 3),
        114,
        dtype=np.uint8
    )

    pad_x = (INPUT_SIZE - new_width) // 2
    pad_y = (INPUT_SIZE - new_height) // 2

    canvas[
        pad_y:pad_y + new_height,
        pad_x:pad_x + new_width
    ] = resized

    rgb = cv2.cvtColor(canvas, cv2.COLOR_BGR2RGB)

    tensor = rgb.astype(np.float32) / 255.0
    tensor = np.transpose(tensor, (2, 0, 1))
    tensor = np.expand_dims(tensor, axis=0)

    return tensor, original_width, original_height, scale, pad_x, pad_y


def detect_image(image_bytes):
    session = get_model()

    (
        tensor,
        original_width,
        original_height,
        scale,
        pad_x,
        pad_y
    ) = preprocess_image(image_bytes)

    input_name = session.get_inputs()[0].name

    outputs = session.run(
        None,
        {input_name: tensor}
    )

    predictions = outputs[0][0].T

    boxes = []
    scores = []
    class_ids = []

    for prediction in predictions:
        class_scores = prediction[4:]
        class_id = int(np.argmax(class_scores))
        confidence = float(class_scores[class_id])

        if confidence < CONFIDENCE_THRESHOLD:
            continue

        center_x, center_y, width, height = prediction[:4]

        x1 = (center_x - width / 2 - pad_x) / scale
        y1 = (center_y - height / 2 - pad_y) / scale
        x2 = (center_x + width / 2 - pad_x) / scale
        y2 = (center_y + height / 2 - pad_y) / scale

        x1 = max(0, min(original_width, x1))
        y1 = max(0, min(original_height, y1))
        x2 = max(0, min(original_width, x2))
        y2 = max(0, min(original_height, y2))

        box_width = x2 - x1
        box_height = y2 - y1

        if box_width <= 0 or box_height <= 0:
            continue

        boxes.append([
            int(round(x1)),
            int(round(y1)),
            int(round(box_width)),
            int(round(box_height))
        ])

        scores.append(confidence)
        class_ids.append(class_id)

    indices = cv2.dnn.NMSBoxes(
        boxes,
        scores,
        CONFIDENCE_THRESHOLD,
        IOU_THRESHOLD
    )

    detections = []

    if len(indices) > 0:
        for index in np.array(indices).flatten():
            class_name = CLASS_NAMES[class_ids[index]]

            detections.append({
                "class_name": class_name,
                "category": CATEGORY_MAP[class_name],
                "confidence": round(scores[index], 4),
                "box": boxes[index]
            })

    detections.sort(
        key=lambda item: item["confidence"],
        reverse=True
    )

    return {
        "detected": len(detections) > 0,
        "count": len(detections),
        "detections": detections,
        "suggested_category": (
            detections[0]["category"] if detections else None
        ),
        "message": (
            "Potential civic issue detected"
            if detections
            else "No issue detected with sufficient confidence"
        )
    }
