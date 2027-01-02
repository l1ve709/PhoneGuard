package io.github.l1ve709.phoneguard;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.qrcode.QRCodeWriter;

final class QrCode {
    private QrCode() { }

    static BitMatrix encode(String text, int size) throws WriterException {
        return new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size);
    }

    /** Reads a code from the brightness values of a camera picture. Returns null if there is none. */
    static String decode(byte[] brightness, int width, int height) {
        try {
            return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(
                    brightness, width, height, 0, 0, width, height, false)))).getText();
        } catch (ReaderException e) {
            return null;
        }
    }
}
