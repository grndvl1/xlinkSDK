LOCAL_PATH :=$(call my-dir) 

include $(CLEAR_VARS) 

LOCAL_MODULE :=xlinkdtsl 

LOCAL_SRC_FILES=xlinkdtsl.cpp 

include $(BUILD_SHARED_LIBRARY) 

APP_PLATFORM := android-19
APP_STL         := gnustl_shared