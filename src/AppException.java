/** An error we show to the user, with an HTTP status code (400, 401, 403, 404, 409). */
public class AppException extends RuntimeException {

    public final int status;

    public AppException(int status, String message) {
        super(message);
        this.status = status;
    }
}
