package com.crio.warmup.stock.quotes;

import com.crio.warmup.stock.dto.AlphavantageCandle;
import com.crio.warmup.stock.dto.AlphavantageDailyResponse;
import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.exception.StockQuoteServiceException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestTemplate;

public class AlphavantageService implements StockQuotesService {

  private static final String API_KEY_ENV = "ALPHAVANTAGE_API_KEY";
  public static final String function = "TIME_SERIES_DAILY_ADJUSTED";
  private final RestTemplate restTemplate;

  protected AlphavantageService(RestTemplate restTemplate) {
    if (restTemplate == null) {
      throw new IllegalArgumentException("RestTemplate must not be null");
    }
    this.restTemplate = restTemplate;
  }

  protected String buildUri(String symbol) {
    String apiKey = System.getenv().getOrDefault(API_KEY_ENV, "YOUR_ALPHAVANTAGE_API_KEY");
    return String.format(
        "https://www.alphavantage.co/query?function=%s&symbol=%s&outputsize=full&apikey=%s",
        function, symbol, apiKey);
  }

  @Override
  public List<Candle> getStockQuote(String symbol, LocalDate from, LocalDate to)
      throws StockQuoteServiceException {
    validateRequest(symbol, from, to);

    try {
      String response = restTemplate.getForObject(buildUri(symbol), String.class);
      if (response == null || response.trim().isEmpty()) {
        throw new StockQuoteServiceException(
            "Alpha Vantage returned an empty response for " + symbol);
      }

      ObjectMapper mapper = new ObjectMapper();
      mapper.registerModule(new JavaTimeModule());
      AlphavantageDailyResponse dailyResponse =
          mapper.readValue(response, AlphavantageDailyResponse.class);

      if (dailyResponse == null || dailyResponse.getCandles() == null
          || dailyResponse.getCandles().isEmpty()) {
        throw new StockQuoteServiceException(
            "Alpha Vantage returned no daily price data for " + symbol
                + ". Check the API key, symbol, and provider rate limits.");
      }

      Map<LocalDate, AlphavantageCandle> prices = dailyResponse.getCandles();
      List<Candle> result = new ArrayList<>();
      for (Map.Entry<LocalDate, AlphavantageCandle> entry : prices.entrySet()) {
        LocalDate date = entry.getKey();
        if (date != null && !date.isBefore(from) && !date.isAfter(to)) {
          AlphavantageCandle candle = entry.getValue();
          if (candle != null) {
            candle.setDate(date);
            result.add(candle);
          }
        }
      }
      result.sort(Comparator.comparing(Candle::getDate));

      if (result.isEmpty()) {
        throw new StockQuoteServiceException(
            "Alpha Vantage returned no prices in the requested date range for " + symbol);
      }
      return result;
    } catch (StockQuoteServiceException e) {
      throw e;
    } catch (Exception e) {
      throw new StockQuoteServiceException(
          "Unable to retrieve or parse Alpha Vantage prices for " + symbol, e);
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
