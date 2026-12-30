package com.webcodein.highconcurrency.context;

import com.webcodein.highconcurrency.domain.RequestContext;

import java.util.concurrent.Callable;

public final class RequestScope {

    public static final ScopedValue<RequestContext> CURRENT = ScopedValue.newInstance();
    private static final RequestContext FALLBACK = new RequestContext("unbound", "public", "standard");

    private RequestScope() {
    }

    public static <T> T runWithContext(RequestContext context, Callable<T> action) throws Exception {
        return ScopedValue.where(CURRENT, context).call(action::call);
    }

    public static RequestContext currentOrDefault() {
        return CURRENT.isBound() ? CURRENT.get() : FALLBACK;
    }
}
