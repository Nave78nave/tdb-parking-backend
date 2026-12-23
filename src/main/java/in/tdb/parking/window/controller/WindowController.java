package in.tdb.parking.window.controller;

import in.tdb.parking.common.Response;
import in.tdb.parking.window.contract.AvailabilityResponse;
import in.tdb.parking.window.contract.CreateWindowRequest;
import in.tdb.parking.window.contract.WindowResponse;
import in.tdb.parking.window.service.WindowService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WindowController {

    private final WindowService service;

    @PostMapping("/api/grounds/{code}/windows")
    public ResponseEntity<Response<WindowResponse>> create(
            @PathVariable String code, @Valid @RequestBody CreateWindowRequest request) {
        WindowResponse window = service.create(code, request);
        return ResponseEntity.created(URI.create("/api/windows/" + window.getId()))
                .body(Response.of(window, "Parking window created"));
    }

    @GetMapping("/api/windows/{id}")
    public Response<WindowResponse> get(@PathVariable UUID id) {
        return Response.of(service.get(id), "Parking window");
    }

    @GetMapping("/api/windows/{id}/availability")
    public Response<AvailabilityResponse> availability(@PathVariable UUID id) {
        return Response.of(service.availability(id), "Availability");
    }
}
