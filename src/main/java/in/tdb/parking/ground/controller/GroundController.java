package in.tdb.parking.ground.controller;

import in.tdb.parking.common.Response;
import in.tdb.parking.ground.contract.CreateGroundRequest;
import in.tdb.parking.ground.contract.GroundResponse;
import in.tdb.parking.ground.contract.GroundStatusRequest;
import in.tdb.parking.ground.contract.UpdateGroundRequest;
import in.tdb.parking.ground.model.GroundStatus;
import in.tdb.parking.ground.service.GroundService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/grounds")
@RequiredArgsConstructor
public class GroundController {

    private final GroundService service;

    @PostMapping
    public ResponseEntity<Response<GroundResponse>> create(
            @Valid @RequestBody CreateGroundRequest request) {
        GroundResponse ground = service.create(request);
        return ResponseEntity.created(URI.create("/api/grounds/" + ground.getCode()))
                .body(Response.of(ground, "Parking ground created"));
    }

    @GetMapping
    public Response<List<GroundResponse>> list(
            @RequestParam(required = false) GroundStatus status) {
        return Response.of(service.list(status), "Parking grounds");
    }

    @GetMapping("/{code}")
    public Response<GroundResponse> get(@PathVariable String code) {
        return Response.of(service.get(code), "Parking ground");
    }

    @PatchMapping("/{code}")
    public Response<GroundResponse> update(
            @PathVariable String code, @Valid @RequestBody UpdateGroundRequest request) {
        return Response.of(service.update(code, request), "Parking ground updated");
    }

    @PatchMapping("/{code}/status")
    public Response<GroundResponse> changeStatus(
            @PathVariable String code, @Valid @RequestBody GroundStatusRequest request) {
        return Response.of(service.changeStatus(code, request.getStatus()), "Status changed");
    }
}
