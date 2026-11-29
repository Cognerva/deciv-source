package com.unciv.app.ios;

import org.robovm.apple.foundation.NSData;
import org.robovm.apple.foundation.NSObject;
import org.robovm.objc.ObjCRuntime;
import org.robovm.objc.annotation.Method;
import org.robovm.objc.annotation.NativeClass;

/** Binding for the Swift {@code DCVGlyphs} class in {@code ios/native} (Core Text glyph drawing). */
@NativeClass("DCVGlyphs")
final class GlyphBridge extends NSObject {
    static {
        ObjCRuntime.bind(GlyphBridge.class);
    }

    private GlyphBridge() {}

    @Method(selector = "setSize:")
    static native void setSize(double size);

    @Method(selector = "ascent")
    static native double ascent();

    @Method(selector = "descent")
    static native double descent();

    @Method(selector = "leading")
    static native double leading();

    /** Width and height as little-endian Int32s, then straight RGBA rows, top to bottom. */
    @Method(selector = "render:")
    static native NSData render(String text);
}
