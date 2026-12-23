package in.tdb.parking.pass.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.stereotype.Component;

@Component
public class QrImageService {

    private static final int SIZE_PIXELS = 320;

    public byte[] png(String text) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            MatrixToImageWriter.writeToStream(
                    new QRCodeWriter()
                            .encode(text, BarcodeFormat.QR_CODE, SIZE_PIXELS, SIZE_PIXELS),
                    "PNG",
                    out);
            return out.toByteArray();
        } catch (WriterException ex) {
            throw new IllegalStateException("Could not draw the QR code", ex);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
