
package com.crio.warmup.stock.quotes;

import com.crio.warmup.stock.dto.AlphavantageCandle;
import com.crio.warmup.stock.dto.AlphavantageDailyResponse;
import com.crio.warmup.stock.dto.Candle;
import static java.time.temporal.ChronoUnit.DAYS;
import static java.time.temporal.ChronoUnit.SECONDS;

import com.crio.warmup.stock.dto.AlphavantageDailyResponse;
import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.exception.StockQuoteServiceException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestTemplate;

// @JsonIgnoreProperties(ignoreUnknown = true)

public class AlphavantageService implements StockQuotesService {
  private static final String API_KEY_ENV = "ALPHAVANTAGE_API_KEY"; 
  public static final String function = "TIME_SERIES_DAILY_ADJUSTED";
  private RestTemplate restTemplate;
  protected AlphavantageService(RestTemplate restTemplate) {
    this.restTemplate = restTemplate;
  }

  protected String buildUri(String symbol) {
     
    String apiKey = System.getenv().getOrDefault(API_KEY_ENV, "YOUR_ALPHAVANTAGE_API_KEY");
    String urlTemplate = String.format("https://www.alphavantage.co/query?function=%s&symbol=%s&output=full&apikey=%s", function, symbol, apiKey);
    return urlTemplate;
  }

  @Override
public List<Candle> getStockQuote(String symbol, LocalDate from, LocalDate to)
        throws JsonProcessingException, StockQuoteServiceException {
    List<Candle> ans = new ArrayList<>();
    try {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        String url = buildUri(symbol);
        System.out.println("Alphavantage API URL: " + url);
        String object = restTemplate.getForObject(url, String.class);
        System.out.println("Alphavantage API Response: " + object);

        if (object == null || object.trim().isEmpty()) {
            throw new StockQuoteServiceException("Received empty or null response from Alphavantage API");
        }

        AlphavantageDailyResponse alphaResponse = mapper.readValue(object, AlphavantageDailyResponse.class);
        System.out.println("Parsed Alphavantage API Response: " + alphaResponse);

        if (alphaResponse == null || alphaResponse.getCandles() == null) {
            throw new StockQuoteServiceException("Invalid response format from Alphavantage API");
        }

        Map<LocalDate, AlphavantageCandle> alphaCandles = alphaResponse.getCandles();

        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            AlphavantageCandle candle = alphaCandles.get(date);
            if (candle != null) {
                candle.setDate(date);
                ans.add(candle);
            }
        }
    } catch (JsonProcessingException e) {
        throw new StockQuoteServiceException("Error processing Alphavantage API response", e);
    } catch (RuntimeException e) {
        throw new StockQuoteServiceException("Runtime exception while communicating with Alphavantage API", e);
    }

    return ans;
}

  
  // TODO: CRIO_TASK_MODULE_ADDITIONAL_REFACTOR
  //  Implement the StockQuoteService interface as per the contracts. Call Alphavantage service
  //  to fetch daily adjusted data for last 20 years.
  //  Refer to documentation here: https://www.alphavantage.co/documentation/
  //  --
  //  The implementation of this functions will be doing following tasks:
  //    1. Build the appropriate url to communicate with third-party.
  //       The url should consider startDate and endDate if it is supported by the provider.
  //    2. Perform third-party communication with the url prepared in step#1
  //    3. Map the response and convert the same to List<Candle>
  //    4. If the provider does not support startDate and endDate, then the implementation
  //       should also filter the dates based on startDate and endDate. Make sure that
  //       result contains the records for for startDate and endDate after filtering.
  //    5. Return a sorted List<Candle> sorted ascending based on Candle#getDate
  //  IMP: Do remember to write readable and maintainable code, There will be few functions like
  //    Checking if given date falls within provided date range, etc.
  //    Make sure that you write Unit tests for all such functions.
  //  Note:
  //  1. Make sure you use {RestTemplate#getForObject(URI, String)} else the test will fail.
  //  2. Run the tests using command below and make sure it passes:
  //    ./gradlew test --tests AlphavantageServiceTest
  //CHECKSTYLE:OFF
    //CHECKSTYLE:ON
  // TODO: CRIO_TASK_MODULE_ADDITIONAL_REFACTOR
  //  1. Write a method to create appropriate url to call Alphavantage service. The method should
  //     be using configurations provided in the {@link @application.properties}.
  //  2. Use this method in #getStockQuote.

}

