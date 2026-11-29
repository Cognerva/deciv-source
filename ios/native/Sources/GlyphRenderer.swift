import CoreGraphics
import CoreText
import Foundation

/// Draws single glyphs for the game's map labels (city names, unit labels), which libGDX renders
/// from a glyph atlas. Core Text falls back through the system fonts, so every script the
/// translations use (CJK, Cyrillic, Greek, Vietnamese...) gets a glyph. Kotlin's
/// `NativeBitmapFontData` asks for one glyph at a time and packs them into its own atlas.
@objc(DCVGlyphs)
public final class DCVGlyphs: NSObject {
    private static var font: CTFont = makeFont(size: 50)

    private static func makeFont(size: Double) -> CTFont {
        CTFontCreateUIFontForLanguage(.system, CGFloat(size), nil)
            ?? CTFontCreateWithName("Helvetica" as CFString, CGFloat(size), nil)
    }

    @objc(setSize:)
    public static func setSize(_ size: Double) {
        font = makeFont(size: size)
    }

    @objc(ascent)
    public static func ascent() -> Double { Double(CTFontGetAscent(font)) }

    @objc(descent)
    public static func descent() -> Double { Double(CTFontGetDescent(font)) }

    /// Space above the ascent, so fallback fonts with taller glyphs (CJK, diacritics) are not clipped.
    @objc(leading)
    public static func leading() -> Double {
        let body = CTFontGetAscent(font) + CTFontGetDescent(font)
        return Double(max(CTFontGetLeading(font), body * 0.2))
    }

    /// Returns width and height as two little-endian Int32s, then the glyph as straight
    /// (not premultiplied) RGBA, rows top to bottom: the layout of a libGDX RGBA8888 Pixmap.
    @objc(render:)
    public static func render(_ text: String) -> Data {
        let ascent = CTFontGetAscent(font)
        let lead = CGFloat(leading())
        let height = max(1, Int((lead + ascent + CTFontGetDescent(font)).rounded(.up)))
        let white = CGColor(red: 1, green: 1, blue: 1, alpha: 1)
        let attributed = NSAttributedString(string: text, attributes: [
            NSAttributedString.Key(kCTFontAttributeName as String): font,
            NSAttributedString.Key(kCTForegroundColorAttributeName as String): white,
        ])
        let line = CTLineCreateWithAttributedString(attributed)
        var width = Int(CTLineGetTypographicBounds(line, nil, nil, nil).rounded(.up))
        var rows = height
        if width <= 0 { width = Int(CTFontGetSize(font)); rows = width }

        var pixels = [UInt8](repeating: 0, count: width * rows * 4)
        pixels.withUnsafeMutableBytes { buffer in
            guard let context = CGContext(
                data: buffer.baseAddress, width: width, height: rows, bitsPerComponent: 8,
                bytesPerRow: width * 4, space: CGColorSpaceCreateDeviceRGB(),
                bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
            ) else { return }
            context.setShouldAntialias(true)
            // Core Graphics is y-up: put the baseline `lead + ascent` below the top edge
            context.textPosition = CGPoint(x: 0, y: CGFloat(rows) - lead - ascent)
            CTLineDraw(line, context)
        }
        // Un-premultiply (white text keeps RGB at 255; colour emoji keep their colours)
        var i = 0
        while i < pixels.count {
            let alpha = Int(pixels[i + 3])
            if alpha > 0 && alpha < 255 {
                for c in 0..<3 { pixels[i + c] = UInt8(min(255, Int(pixels[i + c]) * 255 / alpha)) }
            }
            i += 4
        }
        var data = Data(capacity: 8 + pixels.count)
        withUnsafeBytes(of: Int32(width).littleEndian) { data.append(contentsOf: $0) }
        withUnsafeBytes(of: Int32(rows).littleEndian) { data.append(contentsOf: $0) }
        data.append(contentsOf: pixels)
        return data
    }
}
