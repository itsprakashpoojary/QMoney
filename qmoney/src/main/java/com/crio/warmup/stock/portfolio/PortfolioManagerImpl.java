
package com.crio.warmup.stock.portfolio;

import com.crio.warmup.stock.dto.AnnualizedReturn;
import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.dto.PortfolioTrade;
import com.crio.warmup.stock.quotes.StockQuotesService;
import com.fasterxml.jackson.core.JsonProcessingException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import static java.time.temporal.ChronoUnit.DAYS;
import static java.time.temporal.ChronoUnit.SECONDS;

import com.crio.warmup.stock.dto.AnnualizedReturn;
import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.dto.PortfolioTrade;
import com.crio.warmup.stock.dto.TiingoCandle;
import com.crio.warmup.stock.exception.StockQuoteServiceException;
import com.crio.warmup.stock.quotes.StockQuotesService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import org.springframework.web.client.RestTemplate;

public class PortfolioManagerImpl implements PortfolioManager {




  // private RestTemplate restTemplate;



  protected RestTemplate restTemplate;
private StockQuotesService stockQuotesService;


  // Caution: Do not delete or modify the constructor, or else your build will break!
  // This is absolutely necessary for backward compatibility
  protected PortfolioManagerImpl(RestTemplate restTemplate) {
    if (restTemplate == null) {
      throw new IllegalArgumentException("RestTemplate must not be null");
    }
    this.restTemplate = restTemplate;
    this.stockQuotesService = com.crio.warmup.stock.quotes.StockQuoteServiceFactory.INSTANCE.getService("tiingo", restTemplate);
  }
  PortfolioManagerImpl(StockQuotesService stockQuotesService) {
    if (stockQuotesService == null) {
      throw new IllegalArgumentException("Stock quote service must not be null");
    }
    this.stockQuotesService = stockQuotesService;
  }


  

  //TODO: CRIO_TASK_MODULE_REFACTOR
  // 1. Now we want to convert our code into a module, so we will not call it from main anymore.
  //    Copy your code from Module#3 PortfolioManagerApplication#calculateAnnualizedReturn
  //    into #calculateAnnualizedReturn function here and ensure it follows the method signature.
  // 2. Logic to read Json file and convert them into Objects will not be required further as our
  //    clients will take care of it, going forward.

  // Note:
  // Make sure to exercise the tests inside PortfolioManagerTest using command below:
  // ./gradlew test --tests PortfolioManagerTest

  //CHECKSTYLE:OFF

 


  private Comparator<AnnualizedReturn> getComparator() {
    return Comparator.comparing(AnnualizedReturn::getAnnualizedReturn).reversed();
  }

  //CHECKSTYLE:OFF

  // TODO: CRIO_TASK_MODULE_REFACTOR
  //  Extract the logic to call Tiingo third-party APIs to a separate function.
  //  Remember to fill out the buildUri function and use that.
  protected String buildUri(String symbol, LocalDate startDate, LocalDate endDate) {
    String token = System.getenv().getOrDefault("TIINGO_API_TOKEN", "YOUR_TIINGO_API_TOKEN");
      
    String url = "https://api.tiingo.com/tiingo/daily/" + symbol+ "/prices?startDate="
    + startDate + "&endDate=" + endDate.toString()
    + "&token="+token;
    return url;
  }

  public List<Candle> getStockQuote(String symbol, LocalDate from, LocalDate to)
      throws JsonProcessingException, StockQuoteServiceException {
    return stockQuotesService.getStockQuote(symbol, from, to);
  }
  

  

public AnnualizedReturn getAnnualReturn(PortfolioTrade trade, LocalDate endDate)
      throws StockQuoteServiceException {
    if (trade == null || trade.getPurchaseDate() == null || endDate == null
        || trade.getSymbol() == null || trade.getSymbol().trim().isEmpty()) {
      throw new StockQuoteServiceException("Trade must include a symbol and purchase date, and end date is required");
    }
    long holdingDays = ChronoUnit.DAYS.between(trade.getPurchaseDate(), endDate);
    if (holdingDays <= 0) {
      throw new StockQuoteServiceException("End date must be after the purchase date for "
          + trade.getSymbol());
    }
    try {
      List<Candle> candles = getStockQuote(trade.getSymbol(), trade.getPurchaseDate(), endDate);
      if (candles == null || candles.size() < 2) {
        throw new StockQuoteServiceException("Insufficient historical price data for "
            + trade.getSymbol());
      }
      Candle firstCandle = candles.get(0);
      Candle lastCandle = candles.get(candles.size() - 1);
      if (firstCandle == null || lastCandle == null || firstCandle.getOpen() == null
          || lastCandle.getClose() == null) {
        throw new StockQuoteServiceException("Historical price data is incomplete for "
            + trade.getSymbol());
      }
      double buyPrice = firstCandle.getOpen();
      double sellPrice = lastCandle.getClose();
      if (!Double.isFinite(buyPrice) || !Double.isFinite(sellPrice) || buyPrice <= 0.0
          || sellPrice < 0.0) {
        throw new StockQuoteServiceException("Invalid price data for " + trade.getSymbol());
      }
      double totalReturn = (sellPrice - buyPrice) / buyPrice;
      double annualizedReturn = Math.pow(1.0 + totalReturn, 365.0 / holdingDays) - 1.0;
      if (!Double.isFinite(annualizedReturn)) {
        throw new StockQuoteServiceException("Unable to calculate annualized return for "
            + trade.getSymbol());
      }
      return new AnnualizedReturn(trade.getSymbol(), annualizedReturn, totalReturn);
    } catch (JsonProcessingException e) {
      throw new StockQuoteServiceException("Unable to parse historical prices for "
          + trade.getSymbol(), e);
    }
  }


  public List<AnnualizedReturn> calculateAnnualizedReturn(List<PortfolioTrade> portfolioTrades,
      LocalDate endDate) throws StockQuoteServiceException {
    if (portfolioTrades == null || endDate == null) {
      throw new StockQuoteServiceException("Trades and end date are required");
    }
    List<AnnualizedReturn> annualReturns = new ArrayList<>();
    for (PortfolioTrade trade : portfolioTrades) {
      annualReturns.add(getAnnualReturn(trade, endDate));
    }
    annualReturns.sort(getComparator());
    return annualReturns;
}

@Override
  public List<AnnualizedReturn> calculateAnnualizedReturnParallel(
      List<PortfolioTrade> portfolioTrades, LocalDate endDate, int numThreads)
      throws InterruptedException, StockQuoteServiceException {
    if (portfolioTrades == null || endDate == null || numThreads <= 0) {
      throw new StockQuoteServiceException("Trades, end date, and a positive thread count are required");
    }
    ExecutorService executorService = Executors.newFixedThreadPool(numThreads);
    List<Future<AnnualizedReturn>> futures = new ArrayList<>();
    try {
      for (PortfolioTrade trade : portfolioTrades) {
        futures.add(executorService.submit(() -> getAnnualReturn(trade, endDate)));
      }
      List<AnnualizedReturn> annualizedReturns = new ArrayList<>();
      for (Future<AnnualizedReturn> future : futures) {
        try {
          annualizedReturns.add(future.get(10, TimeUnit.SECONDS));
        } catch (ExecutionException e) {
          Throwable cause = e.getCause();
          throw new StockQuoteServiceException("Parallel return calculation failed",
              cause == null ? e : cause);
        } catch (TimeoutException e) {
          throw new StockQuoteServiceException("Timed out while calculating portfolio returns", e);
        }
      }
      annualizedReturns.sort(getComparator());
      return annualizedReturns;
    } finally {
      for (Future<AnnualizedReturn> future : futures) {
        if (!future.isDone()) {
          future.cancel(true);
        }
      }
      executorService.shutdownNow();
    }
  }


  public Double calculateExtrapolatedAnnualizedReturn(String symbol, LocalDate endDate)
      throws StockQuoteServiceException, JsonProcessingException {
    if (symbol == null || symbol.trim().isEmpty() || endDate == null) {
      throw new StockQuoteServiceException("A stock symbol and end date are required");
    }
    LocalDate startDate = endDate.minusYears(2);
    List<Candle> candles = getStockQuote(symbol, startDate, endDate);
    if (candles == null || candles.size() < 2) {
      throw new StockQuoteServiceException("Insufficient historical data to calculate extrapolated return for "
          + symbol);
    }
    Candle first = candles.get(0);
    Candle last = candles.get(candles.size() - 1);
    if (first == null || last == null || first.getOpen() == null || last.getClose() == null
        || first.getDate() == null || last.getDate() == null) {
      throw new StockQuoteServiceException("Historical price data is incomplete for " + symbol);
    }
    double openingPrice = first.getOpen();
    double closingPrice = last.getClose();
    long holdingDays = ChronoUnit.DAYS.between(first.getDate(), last.getDate());
    if (!Double.isFinite(openingPrice) || !Double.isFinite(closingPrice)
        || openingPrice <= 0.0 || closingPrice < 0.0 || holdingDays <= 0) {
      throw new StockQuoteServiceException("Invalid historical price data for " + symbol);
    }
    double annualizedReturn = Math.pow(closingPrice / openingPrice, 365.0 / holdingDays) - 1.0;
    if (!Double.isFinite(annualizedReturn)) {
      throw new StockQuoteServiceException("Unable to calculate extrapolated return for " + symbol);
    }
    return annualizedReturn;
  }
}
}

 

 

