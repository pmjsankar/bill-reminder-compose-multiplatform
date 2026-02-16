package com.pmj.kmm

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.*
import platform.Foundation.*
import platform.AVFoundation.*
import platform.CoreServices.*
import platform.PhotosUI.*
import platform.darwin.*
import kotlinx.cinterop.*

@Composable
actual fun rememberImagePicker(callback: ImagePickerCallback): ImagePickerLauncher {
    return remember {
        ImagePickerIos(callback)
    }
}

private class ImagePickerIos(private val callback: ImagePickerCallback) : NSObject(), 
    UIImagePickerControllerDelegateProtocol, 
    UINavigationControllerDelegateProtocol,
    PHPickerViewControllerDelegateProtocol,
    ImagePickerLauncher {

    private fun getTopViewController(): UIViewController? {
        val keyWindow = UIApplication.sharedApplication.windows.firstOrNull { (it as UIWindow).isKeyWindow() } as? UIWindow
        return keyWindow?.rootViewController?.let { findTopViewController(it) }
    }

    private fun findTopViewController(vc: UIViewController): UIViewController {
        return vc.presentedViewController?.let { findTopViewController(it) } ?: vc
    }

    override fun launchGallery() {
        val configuration = PHPickerConfiguration()
        configuration.filter = PHPickerFilter.imagesFilter()
        configuration.selectionLimit = 1

        val picker = PHPickerViewController(configuration)
        picker.delegate = this
        getTopViewController()?.presentViewController(picker, true, null)
    }

    override fun launchCamera() {
        if (!UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)) {
            return
        }

        val picker = UIImagePickerController()
        picker.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        picker.delegate = this
        getTopViewController()?.presentViewController(picker, true, null)
    }

    // PHPickerDelegate for Gallery
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, null)
        val result = didFinishPicking.firstOrNull() as? PHPickerResult ?: return
        
        val provider = result.itemProvider
        if (provider.canLoadObjectOfClass(UIImage as NSItemProviderReadingProtocol)) {
            provider.loadObjectOfClass(UIImage as NSItemProviderReadingProtocol) { image, error ->
                if (image != null && image is UIImage) {
                    dispatch_async(dispatch_get_main_queue()) {
                        callback(saveImageAndGetPath(image))
                    }
                }
            }
        }
    }

    // UIImagePickerControllerDelegate for Camera
    override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
        picker.dismissViewControllerAnimated(true, null)
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        if (image != null) {
            callback(saveImageAndGetPath(image))
        }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        picker.dismissViewControllerAnimated(true, null)
    }

    private fun saveImageAndGetPath(image: UIImage): String? {
        val data = UIImageJPEGRepresentation(image, 0.8) ?: return null
        val fileManager = NSFileManager.defaultManager
        val urls = fileManager.URLsForDirectory(NSCachesDirectory, NSUserDomainMask)
        val cachesDirectory = urls.firstOrNull() as? NSURL ?: return null
        
        val fileName = "bill_${NSDate().timeIntervalSince1970}.jpg"
        val fileUrl = cachesDirectory.URLByAppendingPathComponent(fileName) ?: return null
        
        return if (data.writeToURL(fileUrl, true)) {
            fileUrl.path
        } else {
            null
        }
    }
}
