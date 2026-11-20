package com.setlisto;

import com.setlisto.service.impl.GroqClient;

public class GroqClientTest {

	public static void main(String[] args) {
		String apiKey = "apikey";

		try {
			GroqClient groq = new GroqClient(apiKey);
//			System.out.println("Modelos disponibles: " + groq.listModels());

			String respuesta = groq.chat(
				"Responde de forma breve y técnica.",
				"Explica qué es un reverse proxy en dos frases."
			);
			System.out.println(respuesta);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}