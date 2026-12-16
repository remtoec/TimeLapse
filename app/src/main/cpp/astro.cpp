#include <jni.h>
#include <android/bitmap.h>
#include "sky.hpp"
#include "framing.hpp"

using namespace sky;
struct Pixels {
    JNIEnv* env;
    jobject bitmap;
    Mat mat;
    Pixels(JNIEnv* e,jobject b):env(e),bitmap(b){
        AndroidBitmapInfo info{};
        void* data;
        if(AndroidBitmap_getInfo(e,b,&info) || info.format!=ANDROID_BITMAP_FORMAT_RGBA_8888 ||
           AndroidBitmap_lockPixels(e,b,&data))throw runtime_error("ARGB bitmap required");
        mat=Mat(info.height,info.width,CV_8UC4,data,info.stride);
    }
    ~Pixels(){ AndroidBitmap_unlockPixels(env,bitmap); }
};
static void fail(JNIEnv* e,const char* msg){
    if(!e->ExceptionCheck())e->ThrowNew(e->FindClass("java/lang/IllegalStateException"),msg);
}
static jdoubleArray resultArray(JNIEnv* e,const vector<double>& v){
    auto out=e->NewDoubleArray(v.size());
    if(out && !v.empty())e->SetDoubleArrayRegion(out,0,v.size(),v.data());
    return out;
}
extern "C" JNIEXPORT jdoubleArray JNICALL
Java_com_dan_timelapse_Astro_measure(JNIEnv* e,jobject,jobject input,jobject reference,jdouble horizon,jdouble threshold,jdouble tilt){
    try {
        Pixels src(e,input);
        Mat g=luminance(src.mat);
        auto points=stars(g,horizon,tilt);
        Scalar avg,sd;SkyCut(g.size(),horizon,tilt).stats(g,avg,sd);
        vector<double> out={points.size()*sd[0]/(20+avg[0]),double(points.size())};
        if(reference){
            Pixels base(e,reference);
            Mat r=luminance(base.mat);
            auto m=alignStars(points,stars(r,horizon,tilt),g.size());
            if(!m.H.empty()){
                out.insert(out.end(),{double(m.inliers),m.fraction,m.error,m.overlap});
                out.insert(out.end(),m.H.ptr<double>(),m.H.ptr<double>()+9);
                g.release();r.release();
                for(auto l:detect(streakLight(src.mat),streakLight(base.mat),m.H,horizon,threshold,tilt))
                    out.insert(out.end(),{l.a.x,l.a.y,l.b.x,l.b.y,l.score});
            }
        }
        return resultArray(e,out);
    } catch(const exception& ex){ fail(e,ex.what());return nullptr; }
}
extern "C" JNIEXPORT void JNICALL
Java_com_dan_timelapse_Astro_blend(JNIEnv* e,jobject,jobject output,jobject reference,jobject input,jdoubleArray values,jint mode){
    try{
        double v[17];
        if(e->GetArrayLength(values)!=17)throw runtime_error("Invalid layer");
        e->GetDoubleArrayRegion(values,0,17,v);
        Pixels dst(e,output),ref(e,reference),src(e,input);
        composite(dst.mat,ref.mat,src.mat,Mat(3,3,CV_64F,v),Point2f(v[9],v[10]),Point2f(v[11],v[12]),v[13],v[14],v[15],mode,v[16]);
    }catch(const exception& ex){fail(e,ex.what());}
}
extern "C" JNIEXPORT void JNICALL
Java_com_dan_timelapse_Astro_trail(JNIEnv* e,jobject,jobject output,jobject reference,jobject input,
    jdouble horizon,jdouble decay,jint threshold,jdouble opacity,jint kind,jdouble tilt,jdoubleArray mask){
    try {
        Pixels dst(e,output),ref(e,reference),src(e,input);
        if(dst.mat.size()!=src.mat.size() || dst.mat.size()!=ref.mat.size())throw runtime_error("Frame mismatch");
        vector<double> strokes(mask?e->GetArrayLength(mask):0);
        if(!strokes.empty())e->GetDoubleArrayRegion(mask,0,strokes.size(),strokes.data());
        trail(dst.mat,ref.mat,src.mat,horizon,decay,threshold,opacity,kind,tilt,strokes);
    }catch(const exception& ex){fail(e,ex.what());}
}
extern "C" JNIEXPORT void JNICALL
Java_com_dan_timelapse_Astro_stack(JNIEnv* e,jobject,jobject output,jobject reference,jobject input,
    jobject weights,jdoubleArray matrix,jdouble horizon,jboolean ground,jdouble tilt){
    try{
        Pixels dst(e,output),ref(e,reference),src(e,input);
        if(src.mat.size()!=dst.mat.size() || dst.mat.size()!=ref.mat.size())throw runtime_error("Mismatched JPEG");
        double v[9];
        e->GetDoubleArrayRegion(matrix,0,9,v);
        auto counts=static_cast<uchar*>(e->GetDirectBufferAddress(weights));
        if(!counts || e->GetDirectBufferCapacity(weights)<jlong(dst.mat.total()))throw runtime_error("Invalid count buffer");
        Mat n(dst.mat.size(),CV_8U,counts);
        denoise(dst.mat,ref.mat,src.mat,n,Mat(3,3,CV_64F,v),horizon,ground,tilt);
    }catch(const exception& ex){fail(e,ex.what());}
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_com_dan_timelapse_Astro_framing(JNIEnv* e,jobject,jobject input){
    try {
        Pixels src(e,input);
        auto values=framing::fingerprint(luminance(src.mat));
        static_assert(sizeof(jlong)==sizeof(int64_t));
        auto out=e->NewLongArray(values.size());
        if(out && !values.empty())e->SetLongArrayRegion(out,0,values.size(),reinterpret_cast<const jlong*>(values.data()));
        return out;
    }catch(const exception& ex){fail(e,ex.what());return nullptr;}
}

static Vec4b* tileBuffer(JNIEnv* e,jobject buffer,const Mat& image,int y,int rows,int count){
    auto data=static_cast<Vec4b*>(e->GetDirectBufferAddress(buffer));
    if(!data || y<0 || rows<1 || rows>image.rows || y>image.rows-rows || count<1 || count>8 ||
       e->GetDirectBufferCapacity(buffer)<jlong(rows)*image.cols*4*count)throw runtime_error("Invalid stack tile");
    return data;
}
extern "C" JNIEXPORT void JNICALL
Java_com_dan_timelapse_Astro_sampleRows(JNIEnv* e,jobject,jobject input,jobject buffer,jint y,jint rows,
    jdoubleArray matrix,jdouble horizon,jdouble tilt,jboolean ground){
    try{
        Pixels src(e,input);
        double v[9];
        if(e->GetArrayLength(matrix)!=9)throw runtime_error("Invalid alignment");
        e->GetDoubleArrayRegion(matrix,0,9,v);
        Mat tile(rows,src.mat.cols,CV_8UC4,tileBuffer(e,buffer,src.mat,y,rows,1));
        prepareSample(src.mat,tile,y,Mat(3,3,CV_64F,v),horizon,tilt,ground);
    }catch(const exception& ex){fail(e,ex.what());}
}
extern "C" JNIEXPORT void JNICALL
Java_com_dan_timelapse_Astro_mergeRows(JNIEnv* e,jobject,jobject output,jobject buffer,jint y,jint rows,jint count,jboolean clip){
    try{
        Pixels dst(e,output);
        auto data=tileBuffer(e,buffer,dst.mat,y,rows,count);
        robustTile(dst.mat.rowRange(y,y+rows),data,count,clip);
    }catch(const exception& ex){fail(e,ex.what());}
}

extern "C" JNIEXPORT void JNICALL
Java_com_dan_timelapse_Astro_feather(JNIEnv* e,jobject,jobject output,jobject reference,
    jdouble horizon,jdouble tilt,jfloatArray path,jdouble width,jint mode){
    try{
        Pixels dst(e,output),base(e,reference);
        vector<jfloat> values(e->GetArrayLength(path));
        vector<Point2f> edge;
        if(!values.empty())e->GetFloatArrayRegion(path,0,values.size(),values.data());
        for(size_t i=1;i<values.size();i+=2)edge.emplace_back(values[i-1],values[i]);
        featherSky(dst.mat,base.mat,horizon,tilt,edge,width,mode);
    }catch(const exception& ex){fail(e,ex.what());}
}
