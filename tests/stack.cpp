// Optional host stress test. Exercise the production tile kernels without Android I/O.
#include "../app/src/main/cpp/sky.hpp"
#include <cassert>
#include <iostream>
#include <sys/resource.h>
using namespace sky;
int main(){
    setNumThreads(2);
    constexpr int width=5184,height=3888,count=8;
    constexpr int rows=8*1024*1024/(width*4*count);
    static_assert(height%rows!=0);
    Mat src(height,width,CV_8UC4),dst(height,width,CV_8UC4);
    Mat scratch(rows*count,width,CV_8UC4);
    Mat identity=Mat::eye(3,3,CV_64F);
    for(bool clip:{false,true}){
        auto start=getTickCount();
        dst.setTo(Scalar(25,33,40,255));
        // Reference contains an unwanted transient crossing many tile boundaries.
        line(dst,{100,100},{2500,2400},Scalar(255,240,130,255),4);
        for(int y=0;y<height;y+=rows){
            const int n=min(rows,height-y);
            for(int i=0;i<count;i++){
                int delta=i%2?1:-1;
                src.rowRange(y,y+n).setTo(Scalar(25+delta,33+delta,40+delta,255));
                // A second transient appears only in one neighbour.
                if(i==2)src(Rect(20,y,3,n)).setTo(Scalar(200,210,240,255));
                prepareSample(src,scratch.rowRange(i*n,(i+1)*n),y,identity,.75,.1,true);
            }
            robustTile(dst.rowRange(y,y+n),scratch.ptr<Vec4b>(),count,clip);
        }
        auto elapsed=(getTickCount()-start)/getTickFrequency();
        int errors=0;
        for(int y=0;y<height;y++)for(int x=0;x<width;x++){
            auto p=dst.at<Vec4b>(y,x);
            if(abs(p[0]-25)>1 || abs(p[1]-33)>1 || abs(p[2]-40)>1 || p[3]!=255)errors++;
        }
        rusage stats{};
        getrusage(RUSAGE_SELF,&stats);
        cout<<(clip?"clipped mean":"median")<<" rows="<<rows<<" final="<<height%rows
            <<" errors="<<errors<<" seconds="<<elapsed<<" peakKiB="<<stats.ru_maxrss<<endl;
        if(errors)return 1;
    }
}
