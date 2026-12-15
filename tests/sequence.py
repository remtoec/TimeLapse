"""python -m pip install numpy opencv-python-headless"""
import argparse
from pathlib import Path
import numpy as np
import cv2

parser = argparse.ArgumentParser()
parser.add_argument("folder",type=Path)
parser.add_argument("--count",type=int,choices=[12,100,500,1000,3000],default=12)
parser.add_argument("--full",action="store_true")
args=parser.parse_args()
args.folder.mkdir(exist_ok=True,parents=True)
w,h=(5184,3888) if args.full else (1296,972)
scale=w//1296
cv2.setRNGSeed(731)
rng=np.random.default_rng(731)
stars=rng.uniform([0,0,80],[w,h,250],(900,3))
K=np.array([[.64*w,0,w/2],[0,.64*w,h/2],[0,0,1]])
for i in range(args.count):
    t=i+int(i>=5)
    R=cv2.Rodrigues(np.array([.0003,.001,.0006])*t)[0]
    H=K@R@np.linalg.inv(K)
    img=np.zeros((h,w,3),np.uint8)+22
    for (x,y),v in zip(cv2.perspectiveTransform(stars[None,:,:2].copy(),H)[0],stars[:,2]):
        cv2.circle(img,(round(x),round(y)),scale,(v,v,v),-1)
    if i in (2,7):
        cv2.line(img,(300*scale,300*scale),(600*scale,380*scale),
                 (185,220,170) if i==2 else (50,60,48),scale)
    if 3<=i<=6:
        cv2.line(img,((100+i*95)*scale,420*scale),((195+i*95)*scale,420*scale),(140,145,150),scale)
    if i==8:
        for x in range(200,600,24):
            cv2.line(img,(x*scale,100*scale),((x+12)*scale,100*scale),(70,100,220),scale)
    img=cv2.GaussianBlur(img,(0,0),.85*scale)
    if i==9:
        cv2.ellipse(img,(w//2,h//4),(w//3,h//8),0,0,360,(72,72,72),-1)
    cv2.fillPoly(img,[np.array([[0,h],[0,h*4//5],[w//2,h*3//4],[w,h*4//5],[w,h]])],(9,12,15))
    img=cv2.convertScaleAbs(img,alpha=1+.09*np.sin(i))
    cv2.randn(noise:=np.empty_like(img,dtype=np.int16),(0,0,0),(3,3,3))
    img=cv2.add(img,noise,dtype=cv2.CV_8U)
    img[10,12]=255
    assert cv2.imwrite(str(args.folder/f"OM_{t:05}.jpg"),img)
