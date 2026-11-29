package com.unciv.app.ios;

import org.robovm.apple.foundation.NSObject;
import org.robovm.objc.ObjCRuntime;
import org.robovm.objc.annotation.Method;
import org.robovm.objc.annotation.NativeClass;

/** Binding for the Swift {@code DCVReview} class in {@code ios/native}. Main thread only. */
@NativeClass("DCVReview")
final class ReviewBridge extends NSObject {
    static {
        ObjCRuntime.bind(ReviewBridge.class);
    }

    private ReviewBridge() {}

    @Method(selector = "request")
    static native void request();
}
