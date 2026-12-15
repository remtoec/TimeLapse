#include "../app/src/main/cpp/sky.hpp"
#include <sys/resource.h>
#include <iostream>
using namespace sky;
int main(int argc,char**argv){
    setNumThreads(2);
    int frames=argc>1?std::stoi(argv[1]):5;
    Mat base(3888,5184,CV_8UC4,Scalar(22,25,27,255)),acc=base.clone(),frame=base.clone();
    auto start=getTickCount();
    for(int i=0;i<frames;i++){
        circle(frame,Point(i%5000+5,500),2,Scalar(200,201,210,255),-1);
        trail(acc,base,frame,.75,.92,5,1,0);
    }
    double s=(getTickCount()-start)/getTickFrequency();
    struct rusage stats{};
    getrusage(RUSAGE_SELF,&stats);
    std::cout<<frames<<" frames, "<<s<<" s, "<<frames/s<<" fps, "<<stats.ru_maxrss<<" KiB RSS"<<std::endl;
}
