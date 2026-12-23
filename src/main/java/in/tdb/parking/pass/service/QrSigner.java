package in.tdb.parking.pass.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Signs QR contents with HMAC-SHA256, so a pass cannot be made up or altered. */
@Slf4j
@Component
public class QrSigner {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;

    public QrSigner(@Value("${qr.signing-key:}") String signingKey) {
        byte[] bytes = signingKey.getBytes(StandardCharsets.UTF_8);
        if (signingKey.isBlank()) {
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            log.warn(
                    "QR_SIGNING_KEY is not set; using a temporary key. Passes will not verify after"
                            + " a restart or on another instance.");
        }
        this.key = new SecretKeySpec(bytes, ALGORITHM);
    }

    /** Returns {@code base64url(payload).base64url(signature)}. */
    public String sign(String payload) {
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        return encode(bytes) + "." + encode(hmac(bytes));
    }

    /** True only if the text was signed with this key and not changed since. */
    public boolean verify(String qrText) {
        String[] parts = qrText.split("\\.", -1);
        if (parts.length != 2) {
            return false;
        }
        try {
            byte[] payload = Base64.getUrlDecoder().decode(parts[0]);
            byte[] signature = Base64.getUrlDecoder().decode(parts[1]);
            // Constant-time comparison, so timing does not reveal the signature.
            return MessageDigest.isEqual(hmac(payload), signature);
        } catch (IllegalArgumentException notBase64) {
            return false;
        }
    }

    private byte[] hmac(byte[] payload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac.doFinal(payload);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not sign", ex);
        }
    }

    private static String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
