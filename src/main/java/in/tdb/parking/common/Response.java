package in.tdb.parking.common;

/** Envelope for every successful response. */
public record Response<T>(T payload, String message) {

    public static <T> Response<T> of(T payload, String message) {
        return new Response<>(payload, message);
    }
}
