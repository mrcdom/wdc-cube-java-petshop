package br.com.wdc.petshop.presentation;

import java.util.LinkedHashMap;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.i18n.Message;

/**
 * The text of an action's failure, by its code: the catalog has one per item of every error enum, under
 * {@code apiError.<subject>.<name in lower camel case>} ({@code purchase.INVALID_ITEM} is
 * {@code apiError.purchase.invalidItem}), with the failure's params as its arguments.
 */
public final class ApiErrorMessages {

    public static final String PREFIX = "apiError.";

    private ApiErrorMessages() {
    }

    /** The message of {@code failure}, its params as the arguments. */
    public static Message of(ApiException failure) {
        return new Message(keyOf(failure.code()), new LinkedHashMap<String, Object>(failure.params()));
    }

    /**
     * Why a load failed, as an argument of a screen's {@code ...loadFailed} text: an action's refusal in its words,
     * anything else (the server out of reach) as nothing more than the text itself says.
     */
    public static Object reasonOf(Exception caught) {
        return caught instanceof ApiException failure ? of(failure) : "";
    }

    /**
     * Whether a refusal is the request's to show where it was made (a field, a rule, a profile that may not): any but
     * the server's failures and the session's end, which go to the application.
     */
    public static boolean isTheRequests(ApiException refused) {
        var status = refused.error()
                .status();
        return status >= 400 && status < 500 && status != 401 && !refused.is(Api.Error.SESSION_EXPIRED);
    }

    /** The catalog key of {@code error}. */
    public static String keyOf(ApiError error) {
        return keyOf(error.code());
    }

    /** The catalog key of an error code ({@code subject.NAME}). */
    public static String keyOf(String code) {
        var dot = code.lastIndexOf('.');
        return PREFIX + code.substring(0, dot + 1) + lowerCamel(code.substring(dot + 1));
    }

    private static String lowerCamel(String name) {
        var out = new StringBuilder(name.length());
        var upper = false;
        for (var c : name.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
                upper = false;
            }
        }
        return out.toString();
    }

}
