import AppKit

let scriptDirectory = URL(fileURLWithPath: #filePath).deletingLastPathComponent()
let outputDirectory = scriptDirectory.appendingPathComponent("output", isDirectory: true)
let defaultRoot = FileManager.default.fileExists(atPath: scriptDirectory.appendingPathComponent("Clivune_FeatureGraphic_Background_1024x500.png").path)
  ? scriptDirectory.path
  : outputDirectory.path
let base = CommandLine.arguments.dropFirst().first ?? defaultRoot
let root = URL(fileURLWithPath: base, isDirectory: true)

func fail(_ message: String) -> Never {
  fputs("Error: \(message)\n", stderr)
  exit(1)
}

func writePNG(_ rep: NSBitmapImageRep, to url: URL) {
  guard let data = rep.representation(using: .png, properties: [:]) else { fail("Could not encode PNG: \(url.path)") }
  do { try data.write(to: url) } catch { fail("Could not write \(url.path): \(error)") }
}

func writeJPEG(_ rep: NSBitmapImageRep, to url: URL) {
  guard let data = rep.representation(using: .jpeg, properties: [.compressionFactor: 0.94]) else { fail("Could not encode JPEG: \(url.path)") }
  do { try data.write(to: url) } catch { fail("Could not write \(url.path): \(error)") }
}

guard let background = NSImage(contentsOf: root.appendingPathComponent("Clivune_FeatureGraphic_Background_1024x500.png")) else {
  fail("Feature background not found")
}
guard let graphic = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: 1024, pixelsHigh: 500, bitsPerSample: 8, samplesPerPixel: 4, hasAlpha: true, isPlanar: false, colorSpaceName: .deviceRGB, bytesPerRow: 4096, bitsPerPixel: 32) else { fail("Could not allocate banner bitmap") }
guard let context = NSGraphicsContext(bitmapImageRep: graphic) else { fail("Could not create banner graphics context") }

NSGraphicsContext.saveGraphicsState()
NSGraphicsContext.current = context
context.imageInterpolation = .high
background.draw(in: NSRect(x: 0, y: 0, width: 1024, height: 500))

// A restrained left-side veil preserves contrast while leaving the artwork visible.
let veil = NSGradient(colors: [
  NSColor(calibratedRed: 8/255, green: 17/255, blue: 32/255, alpha: 0.30),
  NSColor(calibratedRed: 8/255, green: 17/255, blue: 32/255, alpha: 0.15),
  NSColor(calibratedRed: 8/255, green: 17/255, blue: 32/255, alpha: 0.0)
])!
veil.draw(in: NSRect(x: 0, y: 0, width: 600, height: 500), angle: 0)

func draw(_ text: String, x: CGFloat, y: CGFloat, size: CGFloat, weight: NSFont.Weight, color: NSColor, tracking: CGFloat = 0) {
  let font = NSFont(name: weight == .heavy ? "AvenirNext-Heavy" : (weight == .semibold ? "AvenirNext-DemiBold" : "AvenirNext-Medium"), size: size)
    ?? NSFont.systemFont(ofSize: size, weight: weight)
  let attributes: [NSAttributedString.Key: Any] = [
    .font: font,
    .foregroundColor: color,
    .kern: tracking
  ]
  NSAttributedString(string: text, attributes: attributes).draw(in: NSRect(x: x, y: y, width: 470, height: size + 12))
}

let white = NSColor(calibratedRed: 0.957, green: 0.969, blue: 1, alpha: 1)
let muted = NSColor(calibratedRed: 0.69, green: 0.82, blue: 0.93, alpha: 1)
let cyan = NSColor(calibratedRed: 0.42, green: 0.86, blue: 1, alpha: 1)

draw("CLIVUNE", x: 70, y: 382, size: 22, weight: .semibold, color: cyan, tracking: 4.2)
draw("Keep the feeling.", x: 66, y: 280, size: 44, weight: .heavy, color: white, tracking: -1.2)

NSColor(calibratedRed: 0.42, green: 0.86, blue: 1, alpha: 0.9).setFill()
NSBezierPath(roundedRect: NSRect(x: 70, y: 263, width: 46, height: 4), xRadius: 2, yRadius: 2).fill()

draw("A private film journal.", x: 70, y: 222, size: 20, weight: .semibold, color: white)
draw("Dates, ratings, and moments—just for you.", x: 70, y: 191, size: 15, weight: .regular, color: muted)

NSGraphicsContext.restoreGraphicsState()

writeJPEG(graphic, to: root.appendingPathComponent("Clivune_GooglePlay_FeatureGraphic_1024x500.jpg"))

let iconURL = root.appendingPathComponent("Clivune_GooglePlay_Icon_Source.svg")
guard let iconImage = NSImage(contentsOf: iconURL) else { fail("Could not load SVG icon source") }
guard let iconRep = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: 512, pixelsHigh: 512, bitsPerSample: 8, samplesPerPixel: 4, hasAlpha: true, isPlanar: false, colorSpaceName: .deviceRGB, bytesPerRow: 2048, bitsPerPixel: 32) else { fail("Could not allocate icon bitmap") }
guard let iconContext = NSGraphicsContext(bitmapImageRep: iconRep) else { fail("Could not create icon graphics context") }
NSGraphicsContext.saveGraphicsState()
NSGraphicsContext.current = iconContext
iconContext.imageInterpolation = .high
NSColor.clear.setFill()
NSRect(x: 0, y: 0, width: 512, height: 512).fill()
iconImage.draw(in: NSRect(x: 0, y: 0, width: 512, height: 512))
NSGraphicsContext.restoreGraphicsState()
writePNG(iconRep, to: root.appendingPathComponent("Clivune_GooglePlay_Icon_512x512.png"))

let lockupURL = root.appendingPathComponent("Clivune_Logo_Lockup.svg")
guard let lockupImage = NSImage(contentsOf: lockupURL) else { fail("Could not load logo lockup source") }
guard let lockupRep = NSBitmapImageRep(bitmapDataPlanes: nil, pixelsWide: 760, pixelsHigh: 190, bitsPerSample: 8, samplesPerPixel: 4, hasAlpha: true, isPlanar: false, colorSpaceName: .deviceRGB, bytesPerRow: 3040, bitsPerPixel: 32) else { fail("Could not allocate logo lockup bitmap") }
guard let lockupContext = NSGraphicsContext(bitmapImageRep: lockupRep) else { fail("Could not create logo lockup graphics context") }
NSGraphicsContext.saveGraphicsState()
NSGraphicsContext.current = lockupContext
lockupContext.imageInterpolation = .high
NSColor.clear.setFill()
NSRect(x: 0, y: 0, width: 760, height: 190).fill()
lockupImage.draw(in: NSRect(x: 0, y: 0, width: 760, height: 190))
NSGraphicsContext.restoreGraphicsState()
writePNG(lockupRep, to: root.appendingPathComponent("Clivune_Logo_Lockup.png"))

print("Rendered banner 1024×500 JPEG, icon 512×512 RGBA, and logo lockup PNG")
