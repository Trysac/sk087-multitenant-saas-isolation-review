package io.github.trysac.multitenant_saas_isolation_review;

/** Base error of this library, carrying a stable machine-readable code. */
public class TenantReviewException extends IllegalArgumentException {
  private static final long serialVersionUID = 1L;

  private final String code;

  /**
   * Creates an error.
   *
   * @param code the stable machine-readable code
   * @param message the human-readable message, cut to 200 characters
   */
  public TenantReviewException(String code, String message) {
    super(clip(message));
    this.code = code;
  }

  /**
   * Creates an error with a cause.
   *
   * @param code the stable machine-readable code
   * @param message the human-readable message, cut to 200 characters
   * @param cause the underlying cause
   */
  public TenantReviewException(String code, String message, Throwable cause) {
    super(clip(message), cause);
    this.code = code;
  }

  private static String clip(String message) {
    return message.length() > 200 ? message.substring(0, 200) : message;
  }

  /**
   * Returns the stable machine-readable code.
   *
   * @return the code
   */
  public String code() {
    return code;
  }
}
