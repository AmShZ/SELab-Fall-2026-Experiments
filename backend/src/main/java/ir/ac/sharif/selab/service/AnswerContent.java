package ir.ac.sharif.selab.service;

import ir.ac.sharif.selab.web.BadRequestException;

/** A validated, normalized answer containing exactly one supported representation. */
final class AnswerContent {
    private static final int MAX_TEXT_LENGTH = 5000;
    private static final int MAX_URL_LENGTH = 2000;
    private static final String HTTP_PREFIX = "http://";
    private static final String HTTPS_PREFIX = "https://";

    private final String content;
    private final String url;

    private AnswerContent(String content, String url) {
        this.content = content;
        this.url = url;
    }

    static AnswerContent from(String content, String url) {
        String text = normalize(content);
        String link = normalize(url);
        if ((text == null) == (link == null)) {
            throw new BadRequestException("پاسخ باید متنی یا یک نشانی اینترنتی باشد");
        }
        if (text != null && text.length() > MAX_TEXT_LENGTH) {
            throw new BadRequestException("متن پاسخ بیش از حد مجاز است");
        }
        if (link != null) {
            if (!(link.startsWith(HTTP_PREFIX) || link.startsWith(HTTPS_PREFIX))) {
                throw new BadRequestException("نشانی اینترنتی باید با http یا https شروع شود");
            }
            if (link.length() > MAX_URL_LENGTH) {
                throw new BadRequestException("نشانی اینترنتی بیش از حد مجاز است");
            }
        }
        return new AnswerContent(text, link);
    }

    private static String normalize(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    String content() { return content; }
    String url() { return url; }
}
