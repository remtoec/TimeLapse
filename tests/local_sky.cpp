// Compare detection revisions on the same seeded 8-bit, single-channel residual inputs.
// Compile with -Iapp/src/main/cpp or point -I to a directory holding an earlier sky.hpp.
#include "sky.hpp"
#include <iostream>
using namespace sky;
int main(){
    setNumThreads(2);
    const Mat identity=Mat::eye(3,3,CV_64F);
    for(int contrast: {4,6,8,12}){
        int recovered=0,other=0,emptyHits=0;
        for(int i=0;i<24;i++){
            RNG rng(7719+i);
            Mat ref(960,720,CV_8U),src(ref.size(),CV_8U);
            rng.fill(ref,RNG::NORMAL,8,1.3);
            rng.fill(src,RNG::NORMAL,8,1.3);
            rectangle(src,{20,20},{300,500},Scalar(220),FILLED);
            for(auto* photo:{&src,&ref})
                line(*photo,{650,580},{670,730},Scalar(90),2,LINE_AA);
            emptyHits+=detect(src,ref,identity,.75,3.).size();
            Point a(411+i*8,160+(i*41)%460);
            Point b=a+Point(i%2?19:-19,60);
            line(src,a,b,Scalar(8+contrast),1,LINE_AA);
            bool hit=false;
            for(auto l:detect(src,ref,identity,.75,3.)){
                if(!hit && norm((l.a+l.b)*.5f-Point2f(a+b)*.5f)<22 && norm(l.a-l.b)>25)hit=true;
                else ++other;
            }
            recovered+=hit;
        }
        std::cout<<"contrast="<<contrast<<" found="<<recovered<<"/24 other="<<other
                 <<" control proposals="<<emptyHits<<"/24\n";
    }
}
