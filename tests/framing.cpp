#include "../app/src/main/cpp/framing.hpp"
#include <cassert>
#include <iostream>
using namespace cv;
using namespace std;
static Mat scene(int seed,int shift,double exposure){
    Mat b(216,288,CV_8U,Scalar(22));
    RNG rng(seed);
    for(int n=0;n<350;n++)circle(b,{rng.uniform(1,287),rng.uniform(1,165)},1,Scalar(120),-1);
    if(seed%2)line(b,{42,50},{120,71},Scalar(230),1);
    vector<Point> ground={{0,170},{50+shift,123},{102+shift,169},{172+shift,138},{235+shift,178},{288,140},{288,216},{0,216}};
    fillPoly(b,vector<vector<Point>>{ground},Scalar(7));
    rectangle(b,{90+shift,165},{136+shift,193},Scalar(48),-1);
    Mat noise(b.size(),CV_16S);
    rng.fill(noise,RNG::NORMAL,0,2);
    b.convertTo(b,CV_8U,exposure,3);
    add(b,noise,b,noArray(),CV_8U);
    return b;
}
int main(int argc,char** argv){
    auto ref=framing::fingerprint(scene(20,0,1));
    assert(!ref.empty());
    auto score=[&](const Mat& b){
        auto v=framing::fingerprint(b);
        if(v.empty())return 0.;
        int n=0,m=0,k=0;
        for(size_t i=0;i<v.size();i++){
            n+=__builtin_popcountll(ref[i]);m+=__builtin_popcountll(v[i]);k+=__builtin_popcountll(ref[i]&v[i]);
        }
        return k/sqrt(n*m);
    };
    if(argc==2 && string(argv[1])=="--jpeg-previews"){
        Mat preview(243,324,CV_8UC1);
        int count=0,matched=0;
        while(cin.read(reinterpret_cast<char*>(preview.data),preview.total())){
            if(count==0){
                ref=framing::fingerprint(preview);
                assert(!ref.empty());
            }
            double similarity=score(preview);
            cout<<"Preview "<<count<<": "<<similarity<<endl;
            if(count!=9)assert(similarity>=.80);
            matched+=similarity>=.80;
            count++;
        }
        assert(count==12);
        cout<<"20 MP preview matches "<<matched<<"/"<<count<<endl;
        return 0;
    }
    double low=1,high=0;
    for(int i=1;i<=20;i++){
        low=min(low,score(scene(i,0,.75+i*.03)));
        high=max(high,score(scene(i,38,1.1)));
    }
    cout<<"Same framing min "<<low<<" shifted max "<<high<<endl;
    assert(low>=.80 && high<.80);
    Mat flat(216,288,CV_8U,Scalar(5));
    assert(framing::fingerprint(flat).empty());
    flat.rowRange(0,165).setTo(Scalar(90));
    assert(framing::fingerprint(flat).empty());
}
