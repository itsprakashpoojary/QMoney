package com.crio.warmup.stock.quotes;

import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.dto.TiingoCandle;
import com.crio.warmup.stock.exception.StockQuoteServiceException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.springframework.web.client.RestTemplate;

public class TiingoService implements StockQuotesService {

  private static final String API_TOKEN_ENV = "TIINGO_API_TOKEN";
  private final RestTemplate restTemplate;

  protected TiingoService(RestTemplate restTemplate) {
    if (restTemplate == null) {
      throw new IllegalArgumentException("RestTemplate must not be null");
    }
    this.restTemplate = restTemplate;
  }

  protected String buildUri(String symbol, LocalDate startDate, LocalDate endDate) {
    String token = System.getenv().getOrDefault(API_TOKEN_ENV, "YOUR_TIINGO_API_TOKEN");
    return "https://api.tiingo.com/tiingo/daily/" + symbol + "/prices?startDate="
        + startDate + "&endDate=" + endDate + "&token=" + token;
  }

  @Override
  public List<Candle> getStockQuote(String symbol, LocalDate from, LocalDate to)
      throws StockQuoteServiceException {
    validateRequest(symbol, from, to);

    try {
      String response = restTemplate.getForObject(buildUri(symbol, from, to), String.class);
      if (response == null || response.trim().isEmpty()) {
        throw new StockQuoteServiceException("Tiingo returned an empty response for " + symbol);
      }

      ObjectMapper mapper = new ObjectMapper();
      mapper.registerModule(new JavaTimeModule());
      TiingoCandle[] candles = mapper.readValue(response, TiingoCandle[].class);
      if (candles == null || candles.length == 0) {
        throw new StockQuoteServiceException("Tiingo returned no price data for " + symbol);
      }

      List<Candle> result = new ArrayList<>(Arrays.asList(candles));
      result.sort(Comparator.comparing(Candle::getDate,
          Comparator.nullsLast(Comparator.naturalOrder())));
      result.removeIf(candle -> candle.getDate() == null
          || candle.getDate().isBefore(from) || candle.getDate().isAfter(to));
      if (result.isEmpty()) {
        throw new StockQuoteServiceException("Tiingo returned no prices in the requested date range for "
            + symbol);
      }
      return result;
    } catch (StockQuoteServiceException e) {
      throw e;
    } catch (Exception e) {
      throw new StockQuoteServiceException("Unable to retrieve or parse Tiingo prices for "
          + symbol, e);
    }
  }

  private void validateRequest(String symbol, LocalDate from, LocalDate to)
      throws StockQuoteServiceException {
    if (symbol == null || symbol.trim().isEmpty()) {
      throw new StockQuoteServiceException("Stock symbol must not be blank");
    }
    if (from == null || to == null || !from.isBefore(to)) {
      throw new StockQuoteServiceException("Start date must be before end date");
    }
  }
}
