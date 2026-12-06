// Copyright (c) Giovanni Pellicciotta

package com.pellicciotta.support.mail;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import javax.mail.BodyPart;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MailMessageAlternativeTest {
  @TempDir
  Path dir;

  private static MailMessageBuilder builder() {
    return new MailMessageBuilder().from("sender@example.com").to("receiver@example.com").subject("Digest");
  }

  private static MimeMessage mime(MailMessage message) throws Exception {
    MimeMessage mime = message.toMimeMessage(Session.getInstance(new Properties()));
    mime.saveChanges();
    return mime;
  }

  @Test
  public void alternativeBodyKeepsTheHtmlBodyAndThePlainTextAlternative() throws Exception {
    MailMessage message = builder().alternativeBody("Hello", "<p>Hello</p>").build();
    assertEquals("<p>Hello</p>", message.getBody());
    assertEquals("text/html", message.getBodyMimeType());
    assertEquals("Hello", message.getPlainTextAlternative());
  }

  @Test
  public void otherBodiesHaveNoPlainTextAlternative() throws Exception {
    assertNull(builder().htmlTextBody("<p>Hello</p>").build().getPlainTextAlternative());
    assertNull(builder().plainTextBody("Hello").build().getPlainTextAlternative());
  }

  @Test
  public void aLaterBodyReplacesTheAlternativeBody() throws Exception {
    MailMessage message = builder().alternativeBody("Hello", "<p>Hello</p>").plainTextBody("Bye").build();
    assertEquals("Bye", message.getBody());
    assertNull(message.getPlainTextAlternative());
  }

  @Test
  public void alternativeBodyBecomesAMultipartAlternativeWithPlainTextFirst() throws Exception {
    MimeMessage mime = mime(builder().alternativeBody("Héllo", "<p>Héllo</p>").build());
    assertTrue(mime.getContentType().startsWith("multipart/alternative"), mime.getContentType());
    MimeMultipart alternative = assertInstanceOf(MimeMultipart.class, mime.getContent());
    assertEquals(2, alternative.getCount());
    BodyPart plain = alternative.getBodyPart(0);
    BodyPart html = alternative.getBodyPart(1);
    assertTrue(plain.isMimeType("text/plain"), plain.getContentType());
    assertTrue(plain.getContentType().toLowerCase().contains("charset=utf-8"), plain.getContentType());
    assertEquals("Héllo", plain.getContent());
    assertTrue(html.isMimeType("text/html"), html.getContentType());
    assertTrue(html.getContentType().toLowerCase().contains("charset=utf-8"), html.getContentType());
    assertEquals("<p>Héllo</p>", html.getContent());
  }

  @Test
  public void alternativeBodyWithAnAttachmentNestsTheAlternativeInAMixedMultipart() throws Exception {
    File file = Files.writeString(dir.resolve("report.txt"), "content").toFile();
    MailMessage message = builder().alternativeBody("Hello", "<p>Hello</p>").attachment(new MailAttachment(null, file, "text/plain")).build();
    MimeMessage mime = mime(message);
    assertTrue(mime.getContentType().startsWith("multipart/mixed"), mime.getContentType());
    MimeMultipart mixed = assertInstanceOf(MimeMultipart.class, mime.getContent());
    assertEquals(2, mixed.getCount());
    MimeMultipart alternative = assertInstanceOf(MimeMultipart.class, mixed.getBodyPart(0).getContent());
    assertTrue(alternative.getContentType().startsWith("multipart/alternative"), alternative.getContentType());
    assertEquals(2, alternative.getCount());
    assertEquals("report.txt", mixed.getBodyPart(1).getFileName());
  }
}
