package pro.bakoai.apipvittransaction.utils;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.PsigProcess;

import javax.xml.namespace.QName;
import javax.xml.stream.XMLEventReader;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.events.Attribute;
import javax.xml.stream.events.StartElement;
import javax.xml.stream.events.XMLEvent;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class PsigXmlParser {

  public List<PsigProcess> parse(Path xmlFile) throws Exception {
    List<PsigProcess> out = new ArrayList<>();

    XMLInputFactory f = XMLInputFactory.newFactory();
    try (InputStream is = Files.newInputStream(xmlFile)) {
      XMLEventReader r = f.createXMLEventReader(is);

      String memberBusinessId = null;
      LocalDate processingDate = null;
      String systemStatus = null;

      String currentAssociation = null;

      while (r.hasNext()) {
        XMLEvent e = r.nextEvent();

        if (e.isStartElement()) {
          StartElement se = e.asStartElement();
          String name = se.getName().getLocalPart();

          // Header
          if (name.equals("MemberBusinessID")) {
            memberBusinessId = readText(r);
          } else if (name.equals("ProcessingDate")) {
            processingDate = LocalDate.parse(readText(r));
          } else if (name.equals("SystemStatus")) {
            systemStatus = readText(r);
          }

          // Body > Association
          else if (name.equals("Association")) {
            Attribute attr = se.getAttributeByName(new QName("name"));
            currentAssociation = (attr != null) ? attr.getValue() : null;
          }

          // Body > Association > Transaction
          else if (name.equals("Transaction")) {
            out.add(readTransaction(r, memberBusinessId, processingDate, systemStatus, currentAssociation, xmlFile.getFileName().toString()));
          }
        }
      }
    }
    return out;
  }

  private PsigProcess readTransaction(XMLEventReader r,
                                      String memberBusinessId,
                                      LocalDate processingDate,
                                      String systemStatus,
                                      String association,
                                      String fileName) throws Exception {

    PsigProcess.PsigProcessBuilder b = PsigProcess.builder()
        .memberBusinessId(memberBusinessId)
        .processingDate(processingDate)
        .association(association)
        .fileName(fileName);

    while (r.hasNext()) {
      XMLEvent e = r.nextEvent();
      if (e.isStartElement()) {
        String tag = e.asStartElement().getName().getLocalPart();

        switch (tag) {
          case "TC" -> b.tc(readText(r));
          case "AcquirerBusinessID" -> b.acquirerBusinessId(readText(r));
          case "IssuerBusinessID" -> b.issuerBusinessId(readText(r));
          case "IssuerBIN" -> b.issuerBin(readText(r));
          case "AcquirerBIN" -> b.acquirerBin(readText(r));
          case "AcquirerReferenceNumber" -> b.acquirerReferenceNumber(readText(r));
          case "AccountNumber" -> b.accountNumber(readText(r));
          case "MerchantName" -> b.merchantName(readText(r));
          case "MerchantCity" -> b.merchantCity(readText(r));
          case "MerchantCountryCode" -> b.merchantCountryCode(readText(r));
          case "MerchantCategoryCode" -> b.merchantCategoryCode(readText(r));
          case "TerminalID" -> b.terminalId(readText(r));
          case "PurchaseDate" -> b.purchaseDate(parseDate(readText(r)).toString());
          case "TimeOfPurchase" -> b.timeOfPurchase(parseTime(readText(r)).toString());
          case "RetrievalReferenceNumber" -> b.retrievalReferenceNumber(readText(r));
          case "AuthorizedAmount" -> b.authorizedAmount(parseAmount(readText(r)));
          case "AuthorizationCurrencyCode" -> b.authorizationCurrencyCode(readText(r));
          case "AuthorizationResponseCode" -> b.authorizationResponseCode(readText(r));
          case "DestinationAmount" -> b.destinationAmount(new BigDecimal(readText(r)));
          case "DestinationCurrencyCode" -> b.destinationCurrencyCode(readText(r));
          case "SourceAmount" -> b.sourceAmount(new BigDecimal(readText(r)));
          case "SourceCurrencyCode" -> b.sourceCurrencyCode(readText(r));
          default -> skipIfNeeded(r, tag);
        }
      } else if (e.isEndElement() && e.asEndElement().getName().getLocalPart().equals("Transaction")) {
        break;
      }
    }

    PsigProcess p = b.build();
    // Dérive un statut simple PSIG depuis le code d’autorisation (00 => SUCCESS)
    String status = "00".equals(p.getAuthorizationResponseCode()) ? "SUCCESS" : "OTHER";
    p.setPsigStatus(status);
    p.setCreatedAt(LocalDateTime.now());
    return p;
  }

  private String readText(XMLEventReader r) throws Exception {
    StringBuilder sb = new StringBuilder();
    while (r.hasNext()) {
      XMLEvent e = r.nextEvent();
      if (e.isCharacters()) {
        sb.append(e.asCharacters().getData());
      } else if (e.isEndElement()) {
        // on a atteint la fin de l'élément dont on lit le texte
        break;
      } else if (e.isStartElement()) {
        // si jamais le contenu n'est pas purement textuel, on saute le sous-élément
        skipElement(r);
      }
    }
    return sb.toString().trim();
  }

  private void skipElement(XMLEventReader r) throws Exception {
    int depth = 1;
    while (depth > 0 && r.hasNext()) {
      XMLEvent e = r.nextEvent();
      if (e.isStartElement()) depth++;
      else if (e.isEndElement()) depth--;
    }
  }
  private void skipIfNeeded(XMLEventReader r, String tag) { /* no-op */ }


  private LocalDate parseDate(String s) {
    if (s == null || s.isBlank()) return null;
    // essaie ISO d'abord, sinon ddMMyy / ddMMyyyy
    DateTimeFormatter[] fmts = {
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("ddMMyyyy"),
            DateTimeFormatter.ofPattern("ddMMyy")
    };
    for (var f : fmts) {
      try { return LocalDate.parse(s.trim(), f); } catch (Exception ignore) {}
    }
    throw new IllegalArgumentException("Bad date: " + s);
  }

  private LocalTime parseTime(String s) {
    if (s == null || s.isBlank()) return null;
    DateTimeFormatter[] fmts = {
            DateTimeFormatter.ISO_LOCAL_TIME,                        // HH:mm:ss
            DateTimeFormatter.ofPattern("HHmmss"),                   // HHmmss
            DateTimeFormatter.ofPattern("HHmm")                      // HHmm
    };
    for (var f : fmts) {
      try { return LocalTime.parse(s.trim(), f); } catch (Exception ignore) {}
    }
    throw new IllegalArgumentException("Bad time: " + s);
  }

  private BigDecimal parseAmount(String s) {
    if (s == null || s.isBlank()) return null;
    return new BigDecimal(s.trim());
  }
}
