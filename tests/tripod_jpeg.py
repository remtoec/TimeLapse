"""Round-trip a fixed nine-frame synthetic RGBA fixture through JPEG."""
import sys
import cv2
import numpy as np

batch = np.frombuffer(sys.stdin.buffer.read(), np.uint8).reshape(9, 1280, 960, 4)
for quality in (100, 98, 95, 90, 85, 80):
    for frame in batch:
        bgr = cv2.cvtColor(frame, cv2.COLOR_RGBA2BGR)
        ok, encoded = cv2.imencode(".jpg", bgr, [cv2.IMWRITE_JPEG_QUALITY, quality])
        assert ok
        decoded = cv2.imdecode(encoded, cv2.IMREAD_COLOR)
        sys.stdout.buffer.write(cv2.cvtColor(decoded, cv2.COLOR_BGR2RGBA).tobytes())
