package com.example.demo;

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class AuthFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String uri = request.getRequestURI();

        /*
         * ============================================================
         * PUBLIC REQUESTS
         * ============================================================
         *
         * These pages/endpoints can be accessed without logging in.
         */

        if (isPublicRequest(uri)) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }


        /*
         * ============================================================
         * CHECK LOGIN SESSION
         * ============================================================
         */

        HttpSession session =
                request.getSession(false);

        boolean loggedIn =
                session != null
                &&
                Boolean.TRUE.equals(
                        session.getAttribute("loggedIn")
                );


        /*
         * ============================================================
         * NOT LOGGED IN
         * ============================================================
         *
         * If somebody directly opens:
         *
         * /dashboard.html
         * /transactions.html
         * /gmail.html
         *
         * they will be redirected to login.html.
         */

        if (!loggedIn) {

            /*
             * Direct HTML page request
             */

            if (isProtectedHtmlPage(uri)) {

                response.sendRedirect(
                        request.getContextPath()
                        + "/login.html"
                );

                return;
            }


            /*
             * Backend/API request
             *
             * This is important because dashboard JavaScript
             * requests such as /transactions/... must receive
             * HTTP 401 when there is no login session.
             */

            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED
            );

            response.setContentType(
                    "application/json"
            );

            response.getWriter().write(
                    "{\"error\":\"Authentication required\"}"
            );

            return;
        }


        /*
         * ============================================================
         * LOGGED IN
         * ============================================================
         *
         * Allow the dashboard and its backend APIs to work normally.
         */

        filterChain.doFilter(
                request,
                response
        );
    }


    /*
     * ================================================================
     * PUBLIC REQUEST CHECK
     * ================================================================
     */

    private boolean isPublicRequest(String uri) {

        if (uri == null) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * PUBLIC RUPEE ROUTE LANDING PAGE
         * ------------------------------------------------------------
         */

        if (uri.equals("/")) {
            return true;
        }

        if (uri.equals("/index.html")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * LOGIN PAGE
         * ------------------------------------------------------------
         */

        if (uri.equals("/login.html")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * LOGIN BACKEND
         * ------------------------------------------------------------
         *
         * The user must be able to call /login before a
         * loggedIn session exists.
         */

        if (uri.equals("/login")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * AUTHENTICATION STATUS
         * ------------------------------------------------------------
         */

        if (uri.equals("/auth/status")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * LOGOUT
         * ------------------------------------------------------------
         */

        if (uri.equals("/logout")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * PUBLIC CSS
         * ------------------------------------------------------------
         */

        if (uri.startsWith("/css/")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * PUBLIC JAVASCRIPT
         * ------------------------------------------------------------
         */

        if (uri.startsWith("/js/")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * PUBLIC IMAGES
         * ------------------------------------------------------------
         */

        if (uri.startsWith("/images/")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * PUBLIC FONTS
         * ------------------------------------------------------------
         */

        if (uri.startsWith("/fonts/")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * FAVICON
         * ------------------------------------------------------------
         */

        if (uri.equals("/favicon.ico")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * SPRING ERROR PAGE
         * ------------------------------------------------------------
         */

        if (uri.equals("/error")) {
            return true;
        }


        /*
         * ------------------------------------------------------------
         * EVERYTHING ELSE IS PRIVATE
         * ------------------------------------------------------------
         *
         * This includes:
         *
         * /dashboard.html
         * /transactions.html
         * /gmail.html
         *
         * and:
         *
         * /transactions/...
         * /gmail/...
         */

        return false;
    }


    /*
     * ================================================================
     * PROTECTED HTML PAGE CHECK
     * ================================================================
     */

    private boolean isProtectedHtmlPage(String uri) {

        if (uri == null) {
            return false;
        }


        /*
         * Only actual HTML pages are redirected to login.
         *
         * API requests are handled separately with HTTP 401.
         */

        if (!uri.endsWith(".html")) {
            return false;
        }


        /*
         * These are the private application pages.
         */

        if (uri.equals("/dashboard.html")) {
            return true;
        }

        if (uri.equals("/transactions.html")) {
            return true;
        }

        if (uri.equals("/gmail.html")) {
            return true;
        }


        /*
         * Any other HTML page that isn't explicitly public
         * is also considered protected.
         */

        return true;
    }
}
