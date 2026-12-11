"""Build RHVoice 1.18.4 offline JNI from the included corresponding source."""
from pathlib import Path
import argparse,subprocess
p=argparse.ArgumentParser();p.add_argument('--ndk',type=Path,required=True);p.add_argument('--abis',default='arm64-v8a armeabi-v7a x86_64 x86');a=p.parse_args()
root=Path(__file__).resolve().parents[1];src=root/'third_party/rhvoice/src';build=root/'build/native';build.mkdir(parents=True,exist_ok=True)
makefile='''LOCAL_PATH := $(call my-dir)
SRC := @SRC@
INC := $(SRC)/include $(SRC)/third-party/utf8 $(SRC)/third-party/rapidxml $(SRC)/hts_engine @BOOST@
DEFS := -DENABLE_PKG=0 -DENABLE_SONIC=0 -DPACKAGE=\\\"RHVoice\\\" -DVERSION=\\\"1.18.4\\\" -DDATA_PATH=\\\"\\\" -DCONFIG_PATH=\\\"\\\" -DHTS_EMBEDDED -DMAX_VOLUME=MAX_MAX_VOLUME -DDEFAULT_PUNCTUATION_MODE=RHVoice_punctuation_some -DMAX_RATE=3
include $(CLEAR_VARS)
LOCAL_MODULE := hts_engine
LOCAL_C_INCLUDES := $(INC)
LOCAL_SRC_FILES := $(wildcard $(SRC)/hts_engine/*.c)
include $(BUILD_STATIC_LIBRARY)
include $(CLEAR_VARS)
LOCAL_MODULE := RHVoice_jni
LOCAL_C_INCLUDES := $(INC)
LOCAL_SRC_FILES := $(filter-out $(SRC)/core/unidata.cpp $(SRC)/core/emoji_data.cpp,$(wildcard $(SRC)/core/*.cpp)) $(SRC)/android/RHVoice-core/src/main/jni/native.cpp
LOCAL_CFLAGS := $(DEFS)
LOCAL_CPPFLAGS := -std=c++11 -frtti -fexceptions -Wno-deprecated-declarations -Wno-null-character
LOCAL_STATIC_LIBRARIES := hts_engine
LOCAL_LDFLAGS := -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384
LOCAL_LDLIBS := -lm
include $(BUILD_SHARED_LIBRARY)
'''.replace('@SRC@',str(src)).replace('@BOOST@',str(root/'third_party/rhvoice/external/libs/boost/include'))
(build/'Android.mk').write_text(makefile)
(build/'Application.mk').write_text('APP_STL := c++_static\nAPP_PLATFORM := android-29\nAPP_OPTIM := release\nAPP_SUPPORT_FLEXIBLE_PAGE_SIZES := true\n')
subprocess.run([str(a.ndk.resolve()/'ndk-build'),'NDK_PROJECT_PATH=null','APP_BUILD_SCRIPT='+str(build/'Android.mk'),
    'NDK_APPLICATION_MK='+str(build/'Application.mk'),'NDK_OUT='+str(build/'obj'),'NDK_LIBS_OUT='+str(root/'app/src/main/jniLibs'),
    'APP_ABI='+a.abis,'-j6'],check=True)
