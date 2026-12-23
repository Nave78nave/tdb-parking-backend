package in.tdb.parking.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Envelope for every successful response. */
@Getter
@AllArgsConstructor
public class Response<T> {

    private T payload;

    private String message;

    public static <T> Response<T> of(T payload, String message) {
        return new Response<>(payload, message);
    }
}
