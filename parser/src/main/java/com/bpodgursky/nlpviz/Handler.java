package com.bpodgursky.nlpviz;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;
import org.json.JSONObject;

/**
 * Answers GET /parser?text=...&lang=en|es on AWS Lambda.
 */
public class Handler implements RequestStreamHandler {
  static final int MAX_CHARS = 2000;

  //  Loaded and used once before SnapStart takes its snapshot, so that no visitor waits for it
  private static final AbstractParser ENGLISH = new EnglishParser();
  private static final AbstractParser SPANISH = new SpanishParser();

  static {
    ENGLISH.parse("Bob moved to Paris on the first Monday of May 2012 with 30 dollars.");
    SPANISH.parse("Pedro nació en Lisboa en 1798.");
  }

  @Override
  public void handleRequest(InputStream in, OutputStream out, Context context) throws IOException {
    JSONObject event = new JSONObject(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    out.write(respond(event.optJSONObject("queryStringParameters")).toString().getBytes(StandardCharsets.UTF_8));
  }

  static JSONObject respond(JSONObject params) {
    String text = params == null ? "" : params.optString("text").trim();
    String lang = params == null ? "en" : params.optString("lang", "en");

    if (text.isEmpty()) {
      return response(400, error("Please enter some text."));
    }
    if (text.length() > MAX_CHARS) {
      return response(400, error("Please enter at most " + MAX_CHARS + " characters."));
    }
    return response(200, (lang.equals("es") ? SPANISH : ENGLISH).parse(text).toString());
  }

  private static String error(String message) {
    return new JSONObject().put("error", message).toString();
  }

  private static JSONObject response(int status, String body) {
    return new JSONObject()
        .put("statusCode", status)
        .put("headers", new JSONObject()
            .put("Content-Type", "application/json; charset=utf-8")
            .put("Cache-Control", status == 200 ? "public, max-age=604800" : "no-store"))
        .put("body", body);
  }
}
