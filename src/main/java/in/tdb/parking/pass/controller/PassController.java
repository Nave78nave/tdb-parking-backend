package in.tdb.parking.pass.controller;

import in.tdb.parking.common.Response;
import in.tdb.parking.pass.contract.PassResponse;
import in.tdb.parking.pass.service.PassService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings/{bookingId}/passes")
@RequiredArgsConstructor
public class PassController {

    private final PassService service;

    @GetMapping
    public Response<List<PassResponse>> list(@PathVariable UUID bookingId) {
        return Response.of(service.passes(bookingId), "Parking passes");
    }

    @GetMapping(value = "/{number}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] image(@PathVariable UUID bookingId, @PathVariable int number) {
        return service.image(bookingId, number);
    }
}
