# QMoney – Stock Portfolio Returns Calculator

QMoney is a Java-based stock portfolio analysis application that reads a list of stock trades, retrieves historical market prices, and calculates total and annualized returns for each stock over a selected investment period.

The project demonstrates core Java development concepts through a modular design, external REST API integration, JSON processing, service abstraction, unit testing, and concurrent execution.

## Features

- **Trade input from JSON:** Reads stock symbols, quantities, trade types, and purchase dates from a JSON resource file.
- **Historical stock market data:** Retrieves daily stock price data for a selected date range from external market-data providers.
- **Portfolio return calculation:** Calculates total return and annualized return using the purchase-date opening price and the closing price at the end of the selected period.
- **Return ranking:** Sorts stocks by annualized return, placing stronger performers first.
- **Provider abstraction:** Uses a common stock quote service interface and factory to select a data provider, including Tiingo and Alpha Vantage implementations.
- **Parallel processing:** Includes a thread-pool-based method to calculate returns for multiple trades concurrently.
- **Error handling:** Defines a custom stock quote service exception for market-data and processing errors.
- **Unit testing:** Includes JUnit 5 and Mockito-based tests for application logic, services, and portfolio calculations.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 11 | Application development |
| Gradle | Build and dependency management |
| Spring RestTemplate | HTTP communication with stock-market APIs |
| Jackson | JSON parsing and Java date/time handling |
| JUnit 5 | Unit testing |
| Mockito | Mocking dependencies in tests |
| Log4j 2 | Application logging |
| Tiingo API | Historical stock price data |
| Alpha Vantage API | Alternative market-data provider |

## How It Works

1. The application reads trade details from a JSON file.
2. It selects a stock quote provider through the service factory.
3. The provider retrieves historical daily prices for each stock over the requested date range.
4. The application uses the opening price from the first returned candle and the closing price from the last returned candle.
5. It calculates total return and annualized return for each trade.
6. Results are sorted in descending order by annualized return.

## Return Calculation

**Total Return**

```text
Total Return = (Selling Price - Purchase Price) / Purchase Price
```

**Annualized Return**

```text
Annualized Return = (1 + Total Return) ^ (365 / Holding Period in Days) - 1
```

The implementation uses the elapsed calendar days between the purchase date and the end date to annualize the return. Each trade's percentage return is calculated independently. Quantity and trade type are part of the input model but are not currently used to calculate position size, cash flows, or a quantity-weighted overall portfolio return. The calculation validates the date range and rejects missing, insufficient, or invalid price data.

## Sample Trade Input

The application uses a JSON file similar to the following:

```json
[
  {
    "symbol": "AAPL",
    "quantity": 100,
    "tradeType": "BUY",
    "purchaseDate": "2019-01-02"
  },
  {
    "symbol": "MSFT",
    "quantity": 10,
    "tradeType": "BUY",
    "purchaseDate": "2019-01-02"
  },
  {
    "symbol": "GOOGL",
    "quantity": 50,
    "tradeType": "BUY",
    "purchaseDate": "2019-01-02"
  }
]
```

## Project Structure

```text
QMoney/
├── qmoney/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/crio/warmup/stock/
│   │   │   │   ├── dto/          # Trade, candle and return data models
│   │   │   │   ├── exception/    # Custom stock quote exceptions
│   │   │   │   ├── log/          # Uncaught exception handling
│   │   │   │   ├── portfolio/    # Portfolio calculation and factory
│   │   │   │   └── quotes/       # Stock quote providers and factory
│   │   │   └── resources/       # Configuration and trade JSON
│   │   └── test/
│   │       ├── java/             # JUnit and Mockito tests
│   │       └── resources/        # Test trade datasets
│   ├── build.gradle
│   └── settings.gradle
├── build.gradle
└── README.md
```

## Getting Started

### Prerequisites

- Java 11
- Git
- Internet access to reach the configured stock-market data provider
- A valid API credential for the selected provider

### Clone the Repository

```bash
git clone https://github.com/itsprakashpoojary/QMoney.git
cd QMoney
```

### Configure API Credentials

Set API credentials as environment variables before running the application. The application reads `TIINGO_API_TOKEN` for Tiingo and `ALPHAVANTAGE_API_KEY` for Alpha Vantage. Select the provider with `STOCK_QUOTE_PROVIDER` (`tiingo` by default or `alphavantage`). If a required key is missing, authenticated API requests will fail.

**Important security action:** credentials previously committed to this public repository must be considered compromised. Revoke/rotate the old Tiingo and Alpha Vantage keys in their provider dashboards. Removing a key from the latest source does not remove it from Git history. Never reuse the exposed keys or commit replacement credentials.

### Run Tests

On macOS/Linux:

```bash
./gradlew :qmoney:test
```

On Windows:

```powershell
.\gradlew.bat :qmoney:test
```

**Test note:** the repository includes legacy integration tests that call the live Tiingo API. Set a valid `TIINGO_API_TOKEN` before running the complete test suite; provider availability and rate limits can affect those tests. The quote-service and portfolio unit tests use mocked responses and do not need live credentials.

On macOS/Linux, configure the provider key before running (example for Tiingo):

```bash
export TIINGO_API_TOKEN=your_new_tiingo_token
```

On Windows PowerShell:

```powershell
$env:TIINGO_API_TOKEN = "your_new_tiingo_token"
```

For Alpha Vantage, set `ALPHAVANTAGE_API_KEY` in the same way and select it with `STOCK_QUOTE_PROVIDER=alphavantage`. The default provider is Tiingo (`STOCK_QUOTE_PROVIDER=tiingo`). Alpha Vantage endpoint access and historical-data availability depend on your API plan.

### Run the Application

The application expects a trade JSON resource and an end date in `yyyy-MM-dd` format. For example:

```bash
./gradlew :qmoney:run --args="trades.json 2019-12-12"
```

On Windows:

```powershell
.\gradlew.bat :qmoney:run --args="trades.json 2019-12-12"
```

## Key Concepts Demonstrated

- Object-oriented programming and separation of responsibilities
- Interfaces and factory pattern for pluggable stock quote providers
- REST API integration using Spring RestTemplate
- JSON deserialization using Jackson ObjectMapper
- Financial return calculations
- Exception handling and custom exceptions
- Multithreading with ExecutorService, Callable, and Future
- Unit testing with JUnit 5 and Mockito
- Gradle build and dependency management

## Notes

- QMoney is an educational portfolio-analysis project, not a brokerage or trading platform.
- It calculates returns from historical price data; it does not place trades or provide investment recommendations.
- Actual API availability and rate limits depend on the selected market-data provider.
- Provider credentials are read from `TIINGO_API_TOKEN` and `ALPHAVANTAGE_API_KEY`; keep both values outside source control.
- The full legacy test suite includes live Tiingo integration tests and therefore requires a valid `TIINGO_API_TOKEN` and network access.
- Previously committed credentials remain in Git history even after removal from the latest source. Revoke or rotate both old keys in their provider dashboards, and consider rewriting Git history if you need to remove the exposed values from the repository history.

## License

A license file is not currently included in this repository. Add an appropriate `LICENSE` file before distributing or reusing the project.