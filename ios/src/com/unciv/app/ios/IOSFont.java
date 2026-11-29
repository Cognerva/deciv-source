package com.unciv.app.ios;

import com.badlogic.gdx.graphics.Pixmap;
import com.unciv.ui.components.fonts.FontFamilyData;
import com.unciv.ui.components.fonts.FontImplementation;
import com.unciv.ui.components.fonts.FontMetricsCommon;
import kotlin.sequences.Sequence;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Collections;
import java.util.Iterator;

/**
 * Scene2D text (map labels such as city names) drawn glyph by glyph with Core Text through the
 * Swift {@code DCVGlyphs} class, packed by Unciv's {@code NativeBitmapFontData}. Core Text falls
 * back through the system fonts, so CJK, Cyrillic and every other script in the translations
 * render. (Until 1.1 this used libGDX's Latin-only LSans bitmap font.)
 */
public final class IOSFont implements FontImplementation {
    private int requestedSize = 100;

    @Override
    public void setFontFamily(FontFamilyData fontFamilyData, int size) {
        requestedSize = size;
        GlyphBridge.setSize(size);
    }

    @Override
    public int getFontSize() {
        return requestedSize;
    }

    @Override
    public Pixmap getCharPixmap(String symbolString) {
        byte[] bytes = GlyphBridge.render(symbolString).getBytes();
        ByteBuffer header = ByteBuffer.wrap(bytes, 0, 8).order(ByteOrder.LITTLE_ENDIAN);
        int width = header.getInt();
        int height = header.getInt();
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        ByteBuffer pixels = pixmap.getPixels();
        pixels.position(0);
        pixels.put(bytes, 8, width * height * 4);
        pixels.position(0);
        return pixmap;
    }

    @Override
    public Sequence<FontFamilyData> getSystemFonts() {
        final FontFamilyData defaultFont = FontFamilyData.Companion.getDefault();
        return new Sequence<FontFamilyData>() {
            @Override
            public Iterator<FontFamilyData> iterator() {
                return Collections.singleton(defaultFont).iterator();
            }
        };
    }

    @Override
    public FontMetricsCommon getMetrics() {
        float ascent = (float) GlyphBridge.ascent();
        float descent = (float) GlyphBridge.descent();
        float leading = (float) GlyphBridge.leading();
        return new FontMetricsCommon(ascent, descent, leading + ascent + descent, leading);
    }
}
