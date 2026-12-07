package support;

import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.mockito.Mockito;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Helper dùng chung để tạo mock HttpServletRequest, HttpServletResponse, HttpSession,
 * ServletContext, RequestDispatcher và FilterChain cho Unit Test tầng Controller/Filter.
 */
public class ServletTestSupport {

    public final HttpServletRequest request = mock(HttpServletRequest.class);
    public final HttpServletResponse response = mock(HttpServletResponse.class);
    public final HttpSession session = mock(HttpSession.class);
    public final ServletContext servletContext = mock(ServletContext.class);
    public final ServletConfig servletConfig = mock(ServletConfig.class);
    public final FilterChain filterChain = mock(FilterChain.class);

    private final Map<String, String[]> parameters = new HashMap<>();
    private final Map<String, Object> requestAttributes = new HashMap<>();
    private final Map<String, Object> sessionAttributes = new HashMap<>();
    private final Map<String, Object> contextAttributes = new HashMap<>();
    private final Map<String, String> headers = new HashMap<>();
    private final List<Cookie> addedCookies = new ArrayList<>();
    private final StringWriter responseBuffer = new StringWriter();
    private final PrintWriter printWriter = new PrintWriter(responseBuffer);

    private Cookie[] requestCookies;
    private boolean hasActiveSession = true;
    private boolean sessionInvalidated = false;
    private String redirectUrl;
    private String forwardedPath;

    public ServletTestSupport(String contextPath, String servletPath, String requestURI) {
        when(request.getContextPath()).thenReturn(contextPath);
        when(request.getServletPath()).thenReturn(servletPath);
        when(request.getRequestURI()).thenReturn(requestURI);

        when(servletConfig.getServletContext()).thenReturn(servletContext);

        // Parameter lookups
        when(request.getParameter(anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            String[] vals = parameters.get(key);
            return (vals != null && vals.length > 0) ? vals[0] : null;
        });
        when(request.getParameterValues(anyString())).thenAnswer(inv -> parameters.get(inv.getArgument(0)));
        when(request.getHeader(anyString())).thenAnswer(inv -> headers.get(inv.getArgument(0)));
        when(request.getCookies()).thenAnswer(inv -> requestCookies);

        // Request attributes
        doAnswer(inv -> {
            requestAttributes.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(request).setAttribute(anyString(), any());
        when(request.getAttribute(anyString())).thenAnswer(inv -> requestAttributes.get(inv.getArgument(0)));

        // Session lifecycle & attributes
        when(request.getSession()).thenAnswer(inv -> {
            hasActiveSession = true;
            sessionInvalidated = false;
            return session;
        });
        when(request.getSession(anyBoolean())).thenAnswer(inv -> {
            boolean create = inv.getArgument(0);
            if (!hasActiveSession && !create) {
                return null;
            }
            if (create) {
                hasActiveSession = true;
                sessionInvalidated = false;
            }
            return session;
        });

        doAnswer(inv -> {
            sessionAttributes.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(session).setAttribute(anyString(), any());
        when(session.getAttribute(anyString())).thenAnswer(inv -> sessionAttributes.get(inv.getArgument(0)));
        doAnswer(inv -> {
            sessionAttributes.remove(inv.getArgument(0));
            return null;
        }).when(session).removeAttribute(anyString());
        doAnswer(inv -> {
            sessionInvalidated = true;
            hasActiveSession = false;
            sessionAttributes.clear();
            return null;
        }).when(session).invalidate();

        // ServletContext attributes
        doAnswer(inv -> {
            contextAttributes.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(servletContext).setAttribute(anyString(), any());
        when(servletContext.getAttribute(anyString())).thenAnswer(inv -> contextAttributes.get(inv.getArgument(0)));

        // RequestDispatcher forward capture
        when(request.getRequestDispatcher(anyString())).thenAnswer(inv -> {
            String path = inv.getArgument(0);
            RequestDispatcher dispatcher = mock(RequestDispatcher.class);
            doAnswer(fInv -> {
                forwardedPath = path;
                return null;
            }).when(dispatcher).forward(any(), any());
            return dispatcher;
        });

        // Response redirects, cookies & body writer
        try {
            doAnswer(inv -> {
                redirectUrl = inv.getArgument(0);
                return null;
            }).when(response).sendRedirect(anyString());
            when(response.getWriter()).thenReturn(printWriter);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        doAnswer(inv -> {
            addedCookies.add(inv.getArgument(0));
            return null;
        }).when(response).addCookie(any(Cookie.class));
        Mockito.lenient().doNothing().when(session).setMaxInactiveInterval(anyInt());
    }

    public ServletTestSupport withNoSession() {
        this.hasActiveSession = false;
        return this;
    }

    public ServletTestSupport withParam(String key, String value) {
        if (value == null) {
            parameters.remove(key);
        } else {
            parameters.put(key, new String[]{value});
        }
        return this;
    }

    public ServletTestSupport withParams(String key, String... values) {
        parameters.put(key, values);
        return this;
    }

    public ServletTestSupport withHeader(String name, String value) {
        headers.put(name, value);
        return this;
    }

    public ServletTestSupport withSessionAttr(String key, Object value) {
        this.hasActiveSession = true;
        sessionAttributes.put(key, value);
        return this;
    }

    public ServletTestSupport withCookies(Cookie... cookies) {
        this.requestCookies = cookies;
        return this;
    }

    public <T extends HttpServlet> T initServlet(T servlet) throws ServletException {
        servlet.init(servletConfig);
        return servlet;
    }

    public Object getRequestAttr(String key) {
        return requestAttributes.get(key);
    }

    public Object getSessionAttr(String key) {
        return sessionAttributes.get(key);
    }

    public String getRedirectUrl() {
        return redirectUrl;
    }

    public String getForwardedPath() {
        return forwardedPath;
    }

    public boolean isSessionInvalidated() {
        return sessionInvalidated;
    }

    public String getResponseBody() {
        printWriter.flush();
        return responseBuffer.toString();
    }

    public List<Cookie> getAddedCookies() {
        return Collections.unmodifiableList(addedCookies);
    }

    public Cookie findAddedCookie(String name) {
        return addedCookies.stream()
                .filter(c -> name.equals(c.getName()))
                .findFirst()
                .orElse(null);
    }

    public static void injectField(Object target, String fieldName, Object value) {
        try {
            Field f = target.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("Không thể inject field " + fieldName + " vào " + target.getClass().getSimpleName(), e);
        }
    }
}
