package in.tdb.parking.common;

/** The transaction lost a race and will succeed if run again from the start. */
public class RetryTransactionException extends RuntimeException {}
