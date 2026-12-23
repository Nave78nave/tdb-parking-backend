package in.tdb.parking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import in.tdb.parking.pass.service.QrSigner;
import in.tdb.parking.support.ApiTestSupport;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class PassApiTest extends ApiTestSupport {

    @Autowired private QrSigner signer;

    @Test
    void passes_twoVehicles_giveOneSignedPassEachWithoutPersonalData() throws Exception {
        String booking = bookingId(List.of("KL01AB7001", "KL01AB7002"));

        JsonNode passes = payload(mvc.perform(get("/api/bookings/" + booking + "/passes")));

        assertThat(passes).hasSize(2);
        assertThat(passes.get(1).get("passNumber").asText()).endsWith("/000001-2");
        String qrText = passes.get(1).get("qrText").asText();
        assertThat(signer.verify(qrText)).isTrue();
        String payload =
                new String(
                        Base64.getUrlDecoder().decode(qrText.split("\\.")[0]),
                        StandardCharsets.UTF_8);
        assertThat(payload).contains("KL01AB7002").doesNotContain("Ravi").doesNotContain("+91");
    }

    @Test
    void qrImage_scanned_readsBackTheSignedText() throws Exception {
        String booking = bookingId(List.of("KL01AB7003"));
        String expected =
                payload(mvc.perform(get("/api/bookings/" + booking + "/passes")))
                        .get(0)
                        .get("qrText")
                        .asText();

        byte[] png =
                mvc.perform(get("/api/bookings/" + booking + "/passes/1/qr.png"))
                        .andExpect(status().isOk())
                        .andExpect(content().contentType(MediaType.IMAGE_PNG))
                        .andReturn()
                        .getResponse()
                        .getContentAsByteArray();

        BinaryBitmap bitmap =
                new BinaryBitmap(
                        new HybridBinarizer(
                                new BufferedImageLuminanceSource(
                                        ImageIO.read(new ByteArrayInputStream(png)))));
        assertThat(new QRCodeReader().decode(bitmap).getText()).isEqualTo(expected);
    }

    @Test
    void verify_alteredText_fails() {
        String signed = signer.sign("NLK/2026-27/000001-1|KL01AB1234");
        String forged = signer.sign("NLK/2026-27/000001-1|KL09ZZ9999").split("\\.")[0];

        assertThat(signer.verify(forged + "." + signed.split("\\.")[1])).isFalse();
        assertThat(signer.verify("rubbish")).isFalse();
    }

    @Test
    void passes_cancelledBookingOrUnknownPass_areRefused() throws Exception {
        String booking = bookingId(List.of("KL01AB7004"));
        mvc.perform(get("/api/bookings/" + booking + "/passes/2/qr.png"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/bookings/" + booking + "/cancel")).andExpect(status().isOk());

        mvc.perform(get("/api/bookings/" + booking + "/passes"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PASS_CANCELLED"));
    }

    private String bookingId(List<String> vehicles) throws Exception {
        return payload(
                        book(createWindow(10), uniquePhone(), vehicles)
                                .andExpect(status().isCreated()))
                .get("id")
                .asText();
    }
}
