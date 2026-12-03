package io.github.trysac.multitenant_saas_isolation_review;

/**
 * One isolation finding.
 *
 * @param file the file path relative to the scan root, with forward slashes
 * @param line the 1-based line number
 * @param rule the rule id, for example SK087-R01
 * @param layer the layer the rule belongs to
 * @param message the human-readable explanation
 */
public record Finding(String file, int line, String rule, String layer, String message) {}
