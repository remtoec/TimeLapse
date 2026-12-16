"""Write two independent JPEG decodes for each analysis scale to stdout."""
import sys
import cv2 as cv
import numpy as np

cv.setNumThreads(2)
cv.setRNGSeed(2517)
rng = np.random.default_rng(2517)
w, h = 5184, 3888
K = np.array([[3400.,0,w/2],[0,3400.,h/2],[0,0,1.]])
R = cv.Rodrigues(np.array([.008,.023,.018]))[0]
ref = np.full((h,w),18,np.uint8)
for _ in range(1400):
    x,y = int(rng.integers(40,w-40)),int(rng.integers(40,2750))
    cv.circle(ref,(x,y),3,int(rng.integers(100,255)),-1)
ref = cv.GaussianBlur(ref,(13,13),2)
src = cv.warpPerspective(ref,K@R@np.linalg.inv(K),(w,h),borderValue=18)
for photo in (ref,src):
    photo[2850:] = 33
    cv.line(photo,(4700,2400),(4850,3300),70,7)
    noise = np.empty_like(photo,dtype=np.int16)
    cv.randn(noise,0,2)
    cv.add(photo,noise,dst=photo,dtype=cv.CV_8U)
cv.line(src,(1050,650),(1900,840),95,5)
for mode in (cv.IMREAD_REDUCED_GRAYSCALE_4,cv.IMREAD_REDUCED_GRAYSCALE_2):
    for photo in (ref,src):
        ok,data=cv.imencode('.jpg',photo,[cv.IMWRITE_JPEG_QUALITY,95])
        assert ok
        sys.stdout.buffer.write(cv.imdecode(data,mode).tobytes())
