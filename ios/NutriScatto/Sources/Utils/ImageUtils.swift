import Foundation
import UIKit

enum ImageUtils {
    private static let maxDimension: CGFloat = 1280
    private static let thumbnailDimension: CGFloat = 240

    private static var thumbnailsDirectory: URL {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        let dir = base.appendingPathComponent("NutriScatto/thumbnails", isDirectory: true)
        if !FileManager.default.fileExists(atPath: dir.path) {
            try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        }
        return dir
    }

    static func prepareForAnalysis(_ image: UIImage) -> UIImage {
        let normalized = normalizeOrientation(image)
        return scaleDown(normalized, maxDimension: maxDimension)
    }

    static func normalizeOrientation(_ image: UIImage) -> UIImage {
        if image.imageOrientation == .up {
            return image
        }
        let renderer = UIGraphicsImageRenderer(size: image.size)
        return renderer.image { _ in
            image.draw(in: CGRect(origin: .zero, size: image.size))
        }
    }

    static func scaleDown(_ image: UIImage, maxDimension: CGFloat) -> UIImage {
        let size = image.size
        let longest = max(size.width, size.height)
        guard longest > maxDimension, longest > 0 else {
            return image
        }
        let scale = maxDimension / longest
        let newSize = CGSize(width: (size.width * scale).rounded(), height: (size.height * scale).rounded())
        let format = UIGraphicsImageRendererFormat.default()
        format.scale = 1.0
        let renderer = UIGraphicsImageRenderer(size: newSize, format: format)
        return renderer.image { _ in
            image.draw(in: CGRect(origin: .zero, size: newSize))
        }
    }

    static func saveThumbnail(_ image: UIImage, id: String = UUID().uuidString) -> String? {
        let scaled = scaleDown(normalizeOrientation(image), maxDimension: thumbnailDimension)
        guard let data = scaled.jpegData(compressionQuality: 0.78) else { return nil }
        let fileName = "thumb_\(id).jpg"
        let url = thumbnailsDirectory.appendingPathComponent(fileName)
        do {
            try data.write(to: url, options: .atomic)
            return fileName
        } catch {
            return nil
        }
    }

    static func loadThumbnail(fileName: String?) -> UIImage? {
        guard let fileName, !fileName.isEmpty else { return nil }
        let url = thumbnailsDirectory.appendingPathComponent(fileName)
        guard let data = try? Data(contentsOf: url) else { return nil }
        return UIImage(data: data)
    }

    static func copyThumbnail(fileName: String?, newId: String = UUID().uuidString) -> String? {
        guard let fileName, !fileName.isEmpty else { return nil }
        let sourceURL = thumbnailsDirectory.appendingPathComponent(fileName)
        guard FileManager.default.fileExists(atPath: sourceURL.path) else { return nil }
        let newFileName = "thumb_\(newId).jpg"
        let destURL = thumbnailsDirectory.appendingPathComponent(newFileName)
        do {
            try FileManager.default.copyItem(at: sourceURL, to: destURL)
            return newFileName
        } catch {
            return nil
        }
    }

    static func deleteThumbnail(fileName: String?) {
        guard let fileName, !fileName.isEmpty else { return }
        let url = thumbnailsDirectory.appendingPathComponent(fileName)
        try? FileManager.default.removeItem(at: url)
    }
}
