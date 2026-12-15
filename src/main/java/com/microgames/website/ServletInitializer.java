package com.microgames.website;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.SessionCookieConfig;

public class ServletInitializer extends SpringBootServletInitializer {

	@Override
	protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
		return application.sources(WebsiteApplication.class);
	}

	/**
	 * En Tomcat externo las propiedades server.servlet.session.* no se aplican, así que se fijan aquí.
	 * El nombre sigue siendo JSESSIONID: el juego usa FESESSION y no se pisan.
	 * COOKIE_SECURE=true cuando la web se sirva por https.
	 */
	@Override
	public void onStartup(ServletContext servletContext) throws ServletException {
		SessionCookieConfig cookie = servletContext.getSessionCookieConfig();
		cookie.setHttpOnly(true);
		cookie.setSecure(Boolean.parseBoolean(System.getenv().getOrDefault("COOKIE_SECURE", "false")));
		cookie.setAttribute("SameSite", "Lax");
		super.onStartup(servletContext);
	}

}
