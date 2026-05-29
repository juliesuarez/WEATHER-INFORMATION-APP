import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;


//  WeatherApp - A highly visual, real-time weather information application.
//  Utilizes the Open-Meteo API for real-time forecast and location geocoding.
//  Includes unit conversions, weather histories, custom-designed vector icon engines,
//  dynamic gradient backgrounds, and complete defensive programming layers.
 
public class WeatherApp extends JFrame {

    // Color Tokens & Theme Constants
    private static final Color COLOR_PRIMARY = new Color(255, 255, 255);
    private static final Color COLOR_TEXT_DARK = new Color(33, 37, 41);
    private static final Color COLOR_TEXT_LIGHT = new Color(248, 249, 250);
    private static final Color COLOR_CARD_BG = new Color(255, 255, 255, 45); // Glassmorphism effect

    // Application State Management 
    private boolean isCelsius = true;
    private String currentSkyTime = "Afternoon"; // Controlled by current hour or manual selector
    private final List<SearchHistoryItem> searchHistory = new ArrayList<>();
    private WeatherData currentWeatherData = null;

    //UI Component Declarations
    private GradientPanel backgroundPanel;
    private JTextField searchInputField;
    private JButton searchButton;
    private JToggleButton unitMetricBtn;
    private JToggleButton unitImperialBtn;
    
    // Primary display cards
    private JLabel locationLabel;
    private JLabel temperatureLabel;
    private JLabel conditionTextLabel;
    private VectorWeatherIcon currentConditionIcon;
    private JLabel humidityValLabel;
    private JLabel windValLabel;
    
    // Forecast display elements
    private JPanel forecastContainerPanel;
    private final ForecastPanel[] forecastPanels = new ForecastPanel[3];
    
    // Sidebar list for search history
    private DefaultListModel<String> historyListModel;
    private JList<String> historyJList;
    
    // Dynamic background controller box
    private JComboBox<String> skyOverrideSelector;

    
    // Constructor: Configures core Swing layouts, frames, components and loads initial state.
    
    public WeatherApp() {
        super("Global Weather Station");
        setupUI();
        loadInitialWeather();
    }

    
    //  Sets up the complete Swing components hierarchy.
    
    private void setupUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 680);
        setMinimumSize(new Dimension(850, 600));
        setLocationRelativeTo(null);

        // Core dynamic gradient layout serving as content viewport
        backgroundPanel = new GradientPanel();
        backgroundPanel.setLayout(new BorderLayout(15, 15));
        backgroundPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        setContentPane(backgroundPanel);

        // --- TOP NAVIGATION PANEL (Query input & unit selectors) ---
        JPanel topBar = new JPanel(new BorderLayout(15, 0));
        topBar.setOpaque(false);

        // Search panel
        JPanel searchBoxPanel = new JPanel(new BorderLayout(5, 0));
        searchBoxPanel.setOpaque(false);
        
        searchInputField = new JTextField("London");
        searchInputField.setFont(new Font("SansSerif", Font.PLAIN, 15));
        searchInputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 255, 255, 100), 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        searchInputField.setBackground(new Color(255, 255, 255, 200));
        searchInputField.setForeground(COLOR_TEXT_DARK);
        
        // Bind search triggers
        searchInputField.addActionListener(e -> triggerWeatherSearch());

        searchButton = new JButton("Search Location");
        styleButton(searchButton);
        searchButton.addActionListener(e -> triggerWeatherSearch());

        searchBoxPanel.add(searchInputField, BorderLayout.CENTER);
        searchBoxPanel.add(searchButton, BorderLayout.EAST);

        // Unit conversions panel
        JPanel unitTogglePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        unitTogglePanel.setOpaque(false);

        ButtonGroup unitGroup = new ButtonGroup();
        unitMetricBtn = new JToggleButton("Metric (°C, km/h)", true);
        unitImperialBtn = new JToggleButton("Imperial (°F, mph)", false);
        
        styleToggleButton(unitMetricBtn);
        styleToggleButton(unitImperialBtn);
        
        unitGroup.add(unitMetricBtn);
        unitGroup.add(unitImperialBtn);

        unitMetricBtn.addActionListener(e -> changeUnitSystem(true));
        unitImperialBtn.addActionListener(e -> changeUnitSystem(false));

        unitTogglePanel.add(unitMetricBtn);
        unitTogglePanel.add(unitImperialBtn);

        topBar.add(searchBoxPanel, BorderLayout.CENTER);
        topBar.add(unitTogglePanel, BorderLayout.EAST);
        backgroundPanel.add(topBar, BorderLayout.NORTH);

        //CENTER SECTION (Primary content visualization cards) 
        JPanel coreContainer = new JPanel(new GridBagLayout());
        coreContainer.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        // Visual Main Weather Display Block
        JPanel mainWeatherCard = createGlassCard();
        mainWeatherCard.setLayout(new BorderLayout(10, 15));
        mainWeatherCard.setBorder(new EmptyBorder(25, 25, 25, 25));

        // Text locations label
        locationLabel = new JLabel("Loading location details...", JLabel.LEFT);
        locationLabel.setFont(new Font("SansSerif", Font.BOLD, 26));
        locationLabel.setForeground(COLOR_TEXT_LIGHT);
        mainWeatherCard.add(locationLabel, BorderLayout.NORTH);

        // Temperature display grid & Large Icon
        JPanel centerWeatherGrid = new JPanel(new GridLayout(1, 2, 10, 0));
        centerWeatherGrid.setOpaque(false);

        // Raw values representation
        JPanel valueRepresentations = new JPanel(new GridLayout(2, 1));
        valueRepresentations.setOpaque(false);
        
        temperatureLabel = new JLabel("--°C", JLabel.LEFT);
        temperatureLabel.setFont(new Font("SansSerif", Font.BOLD, 64));
        temperatureLabel.setForeground(COLOR_TEXT_LIGHT);
        
        conditionTextLabel = new JLabel("Please wait while loading weather...", JLabel.LEFT);
        conditionTextLabel.setFont(new Font("SansSerif", Font.ITALIC, 18));
        conditionTextLabel.setForeground(COLOR_TEXT_LIGHT);

        valueRepresentations.add(temperatureLabel);
        valueRepresentations.add(conditionTextLabel);

        // Animated Vector Icon Wrapper
        currentConditionIcon = new VectorWeatherIcon(0, 120);
        
        centerWeatherGrid.add(valueRepresentations);
        centerWeatherGrid.add(currentConditionIcon);
        mainWeatherCard.add(centerWeatherGrid, BorderLayout.CENTER);

        // Sub-elements dashboard (Humidity, wind speed indexes)
        JPanel environmentalDashboard = new JPanel(new GridLayout(1, 2, 10, 0));
        environmentalDashboard.setOpaque(false);
        environmentalDashboard.setPreferredSize(new Dimension(0, 70));

        JPanel humidityBox = createDataBox("Relative Humidity", humidityValLabel = new JLabel("--%", JLabel.CENTER));
        JPanel windBox = createDataBox("Wind Speed", windValLabel = new JLabel("-- km/h", JLabel.CENTER));

        environmentalDashboard.add(humidityBox);
        environmentalDashboard.add(windBox);
        mainWeatherCard.add(environmentalDashboard, BorderLayout.SOUTH);

        gbc.gridx = 0;
        gbc.weightx = 0.65;
        coreContainer.add(mainWeatherCard, gbc);

        // Sidebar search history logger panel
        JPanel sidebarCard = createGlassCard();
        sidebarCard.setLayout(new BorderLayout(5, 10));
        sidebarCard.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel historyHeader = new JLabel("Search History", JLabel.LEFT);
        historyHeader.setFont(new Font("SansSerif", Font.BOLD, 16));
        historyHeader.setForeground(COLOR_TEXT_LIGHT);
        sidebarCard.add(historyHeader, BorderLayout.NORTH);

        historyListModel = new DefaultListModel<>();
        historyJList = new JList<>(historyListModel);
        historyJList.setBackground(new Color(0, 0, 0, 50));
        historyJList.setForeground(COLOR_TEXT_LIGHT);
        historyJList.setFont(new Font("SansSerif", Font.PLAIN, 13));
        historyJList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        
        // Handle double clicks to load from search history
        historyJList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    loadFromSelectedHistory();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(historyJList);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        sidebarCard.add(scrollPane, BorderLayout.CENTER);

        // Action buttons inside sidebar history
        JButton reloadHistoryBtn = new JButton("Restore Query");
        styleButton(reloadHistoryBtn);
        reloadHistoryBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        reloadHistoryBtn.addActionListener(e -> loadFromSelectedHistory());
        sidebarCard.add(reloadHistoryBtn, BorderLayout.SOUTH);

        gbc.gridx = 1;
        gbc.weightx = 0.35;
        coreContainer.add(sidebarCard, gbc);

        backgroundPanel.add(coreContainer, BorderLayout.CENTER);

        // --- BOTTOM SECTION (Forecast and manual dynamics selector) ---
        JPanel bottomContainer = new JPanel(new BorderLayout(15, 15));
        bottomContainer.setOpaque(false);

        // Forecast container
        forecastContainerPanel = createGlassCard();
        forecastContainerPanel.setLayout(new GridLayout(1, 3, 10, 0));
        forecastContainerPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        for (int i = 0; i < 3; i++) {
            forecastPanels[i] = new ForecastPanel();
            forecastContainerPanel.add(forecastPanels[i]);
        }
        bottomContainer.add(forecastContainerPanel, BorderLayout.CENTER);

        // Controller configuration section (Manual overrides for Dynamic Skies)
        JPanel controllerCard = createGlassCard();
        controllerCard.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 10));
        controllerCard.setPreferredSize(new Dimension(200, 0));

        JLabel selectSkyLabel = new JLabel("Skies:", JLabel.RIGHT);
        selectSkyLabel.setForeground(COLOR_TEXT_LIGHT);
        selectSkyLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        String[] times = {"Morning", "Afternoon", "Evening", "Night"};
        skyOverrideSelector = new JComboBox<>(times);
        skyOverrideSelector.setSelectedItem("Afternoon");
        skyOverrideSelector.setFont(new Font("SansSerif", Font.PLAIN, 12));
        skyOverrideSelector.addActionListener(e -> {
            currentSkyTime = (String) skyOverrideSelector.getSelectedItem();
            backgroundPanel.repaint();
        });

        controllerCard.add(selectSkyLabel);
        controllerCard.add(skyOverrideSelector);
        bottomContainer.add(controllerCard, BorderLayout.EAST);

        backgroundPanel.add(bottomContainer, BorderLayout.SOUTH);
    }

    
    // Common component decorator styles for buttons
    
    private void styleButton(JButton button) {
        button.setBackground(new Color(255, 255, 255, 80));
        button.setForeground(COLOR_TEXT_LIGHT);
        button.setFont(new Font("SansSerif", Font.BOLD, 14));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_PRIMARY, 1, true),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(new Color(255, 255, 255, 140));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(new Color(255, 255, 255, 80));
            }
        });
    }

    
    // Styles dynamic unit toggle components.
    
    private void styleToggleButton(JToggleButton button) {
        button.setBackground(new Color(255, 255, 255, 40));
        button.setForeground(COLOR_TEXT_LIGHT);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_PRIMARY, 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!button.isSelected()) {
                    button.setBackground(new Color(255, 255, 255, 90));
                }
            }
            @Override
            public void mouseExited(MouseEvent e) {
                if (!button.isSelected()) {
                    button.setBackground(new Color(255, 255, 255, 40));
                }
            }
        });
        button.addActionListener(e -> {
            button.setBackground(new Color(255, 255, 255, 180));
            button.setForeground(COLOR_TEXT_DARK);
        });
    }

    
    // Creates standard Glassmorphism style layouts for visual panels
    
    private JPanel createGlassCard() {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(COLOR_CARD_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(new Color(255, 255, 255, 80));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        return card;
    }

    
    // Creates rounded indicators displaying parameters like Wind and Humidity.
    
    private JPanel createDataBox(String title, JLabel valueLabel) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 2));
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JLabel titleLabel = new JLabel(title, JLabel.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        titleLabel.setForeground(new Color(240, 240, 240, 200));

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        valueLabel.setForeground(COLOR_TEXT_LIGHT);

        wrapper.add(titleLabel, BorderLayout.NORTH);
        wrapper.add(valueLabel, BorderLayout.CENTER);

        return wrapper;
    }

    
    // Loads initial dummy weather or default location to guarantee proper initialization state.
    
    private void loadInitialWeather() {
        triggerWeatherSearch();
    }

    
    // Master Search Executer - Resolves inputs and loads forecast on worker threads.
    
    private void triggerWeatherSearch() {
        String inputQuery = searchInputField.getText().trim();
        if (inputQuery.isEmpty()) {
            displayErrorPopup("Search input cannot be empty!");
            return;
        }

        searchButton.setEnabled(false);
        searchButton.setText("Locating...");
        conditionTextLabel.setText("Connecting to server...");

        // Fire HTTP requests over non-UI Background Thread
        SwingWorker<WeatherData, Void> weatherLoader = new SwingWorker<WeatherData, Void>() {
            private String resolvedAddress = "";
            private String parseErrorMessage = "";

            @Override
            protected WeatherData doInBackground() {
                try {
                    double latitude;
                    double longitude;

                    // Support explicit decimal lat, lon inputs directly
                    if (inputQuery.matches("^-?\\d+(\\.\\d+)?,\\s*-?\\d+(\\.\\d+)?$")) {
                        String[] coords = inputQuery.split(",");
                        latitude = Double.parseDouble(coords[0].trim());
                        longitude = Double.parseDouble(coords[1].trim());
                        resolvedAddress = "Coordinates: " + String.format("%.3f, %.3f", latitude, longitude);
                    } else {
                        // Forward name string searches to geocoder endpoint
                        String geocodeUrl = "https://geocoding-api.open-meteo.com/v1/search?name=" 
                                + URLEncoder.encode(inputQuery, StandardCharsets.UTF_8.toString()) 
                                + "&count=1&language=en&format=json";
                        
                        String geocodeJson;
                        try {
                            geocodeJson = fetchPayload(geocodeUrl);
                        } catch (Exception ex) {
                            parseErrorMessage = "Geocoding service unavailable.\nVerify active network interface or local proxy setups.\nError: " + ex.getMessage();
                            return null;
                        }

                        if (geocodeJson == null || !geocodeJson.contains("\"results\"")) {
                            parseErrorMessage = "City not found: '" + inputQuery + "'. Please check spelling.";
                            return null;
                        }

                        // Manually parse Geocoding fields
                        Double parsedLat = extractDoubleValue(geocodeJson, "latitude");
                        Double parsedLon = extractDoubleValue(geocodeJson, "longitude");
                        String cityName = extractStringValue(geocodeJson, "name");
                        String country = extractStringValue(geocodeJson, "country");

                        if (parsedLat == null || parsedLon == null) {
                            parseErrorMessage = "Could not parse geo-coordinates for: " + inputQuery;
                            return null;
                        }

                        latitude = parsedLat;
                        longitude = parsedLon;
                        resolvedAddress = cityName + (country != null ? ", " + country : "");
                    }

                    // Query actual core Weather Database
                    String weatherApiUrl = "https://api.open-meteo.com/v1/forecast?latitude=" + latitude 
                            + "&longitude=" + longitude 
                            + "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m"
                            + "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto";

                    String weatherJson;
                    try {
                        weatherJson = fetchPayload(weatherApiUrl);
                    } catch (Exception ex) {
                        parseErrorMessage = "Weather service query failed.\nConnection timed out or was refused.\nError: " + ex.getMessage();
                        return null;
                    }

                    if (weatherJson == null) {
                        parseErrorMessage = "Meteorological database returned empty metadata.";
                        return null;
                    }

                    WeatherData data = parseWeatherData(weatherJson, resolvedAddress);
                    if (data == null) {
                        parseErrorMessage = "Failed to parse meteorological response structures.";
                        return null;
                    }

                    return data;

                } catch (Exception ex) {
                    parseErrorMessage = "Internal system exception: " + ex.getMessage();
                    return null;
                }
            }

            @Override
            protected void done() {
                searchButton.setEnabled(true);
                searchButton.setText("Search Location");

                try {
                    WeatherData data = get();
                    if (data == null) {
                        displayErrorPopup(parseErrorMessage.isEmpty() ? "Unknown connectivity issue encountered." : parseErrorMessage);
                        conditionTextLabel.setText("Query failed.");
                    } else {
                        currentWeatherData = data;
                        renderWeatherData();
                        appendHistoryLog(data);
                    }
                } catch (Exception e) {
                    displayErrorPopup("Thread allocation exception: " + e.getMessage());
                }
            }
        };

        weatherLoader.execute();
    }

    
    //  Executes standard Java URL HTTP connections with native retry loops.
    //  Propagates exceptions transparently up to the worker thread for descriptive debugging alerts.
     
    private String fetchPayload(String urlStr) throws Exception {
        int retries = 5;
        int delay = 1000;
        Exception lastException = null;
        
        while (retries-- > 0) {
            HttpURLConnection conn = null;
            BufferedReader reader = null;
            try {
                URL url = new URL(urlStr);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                
                int status = conn.getResponseCode();
                if (status == 200) {
                    reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder output = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line);
                    }
                    return output.toString();
                } else {
                    throw new java.io.IOException("HTTP Error Status: " + status);
                }
            } catch (Exception ex) {
                lastException = ex;
                // Safely retry loop via exponential backoff
            } finally {
                try { if (reader != null) reader.close(); } catch (Exception ignored) {}
                if (conn != null) conn.disconnect();
            }

            if (retries > 0) {
                try {
                    Thread.sleep(delay);
                    delay *= 2; // Exponential Backoff
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        if (lastException != null) {
            throw lastException;
        }
        return null;
    }


    // Low-level JSON parser translating parsed payloads into internal Data Models.
    //  Slices target sub-blocks to prevent property collision matching of keys inside unit groups.
    private WeatherData parseWeatherData(String json, String resolvedName) {
        try {
            WeatherData data = new WeatherData();
            data.locationName = resolvedName;

            // Target the "current" object only to prevent matching unit strings like "°C" inside "current_units"
            int currentStart = json.indexOf("\"current\":");
            if (currentStart == -1) return null;
            int dailyStart = json.indexOf("\"daily\":");
            
            String currentSection = (dailyStart != -1 && dailyStart > currentStart) 
                ? json.substring(currentStart, dailyStart) 
                : json.substring(currentStart);

            // Parse numerical parameters purely from our targeted substring
            Double currentTemp = extractDoubleValue(currentSection, "temperature_2m");
            Double humidity = extractDoubleValue(currentSection, "relative_humidity_2m");
            Double windSpeed = extractDoubleValue(currentSection, "wind_speed_10m");
            Double code = extractDoubleValue(currentSection, "weather_code");

            if (currentTemp == null) return null; // Corrupted weather response structure

            data.currentTempCelsius = currentTemp;
            data.humidityPercentage = humidity != null ? humidity.intValue() : 0;
            data.windSpeedKmh = windSpeed != null ? windSpeed : 0.0;
            data.weatherCode = code != null ? code.intValue() : 0;

            // Daily Forecast arrays parsing
            data.forecasts = new ArrayList<>();
            int codeIdx = json.indexOf("\"weather_code\":[");
            int maxIdx = json.indexOf("\"temperature_2m_max\":[");
            int minIdx = json.indexOf("\"temperature_2m_min\":[");

            if (codeIdx != -1 && maxIdx != -1 && minIdx != -1) {
                String subCodes = json.substring(codeIdx + 16, json.indexOf("]", codeIdx));
                String subMax = json.substring(maxIdx + 22, json.indexOf("]", maxIdx));
                String subMin = json.substring(minIdx + 22, json.indexOf("]", minIdx));

                String[] codesArr = subCodes.split(",");
                String[] maxArr = subMax.split(",");
                String[] minArr = subMin.split(",");

                int daysCount = Math.min(codesArr.length, 3);
                for (int i = 0; i < daysCount; i++) {
                    ForecastDay day = new ForecastDay();
                    day.weatherCode = Integer.parseInt(codesArr[i].trim());
                    day.maxTempCelsius = Double.parseDouble(maxArr[i].trim());
                    day.minTempCelsius = Double.parseDouble(minArr[i].trim());
                    day.dayIndex = i + 1;
                    data.forecasts.add(day);
                }
            }

            return data;
        } catch (Exception ex) {
            return null;
        }
    }

    
    //  Maps weather condition descriptions directly out of Standard WMO Weather Codes.

    private String resolveWeatherCodeDescription(int code) {
        if (code == 0) return "Clear Sky";
        if (code >= 1 && code <= 3) return "Partly Cloudy";
        if (code == 45 || code == 48) return "Foggy Weather";
        if (code >= 51 && code <= 57) return "Light Drizzle";
        if (code >= 61 && code <= 67) return "Rain Showers";
        if (code >= 71 && code <= 77) return "Snow Flurry";
        if (code >= 80 && code <= 82) return "Heavy Rain";
        if (code >= 85 && code <= 86) return "Heavy Snow Storm";
        if (code >= 95 && code <= 99) return "Thunderstorm Lightning";
        return "Unknown Atmosphere";
    }

    
    // Renders loaded model states onto active graphical elements.
    private void renderWeatherData() {
        if (currentWeatherData == null) return;

        locationLabel.setText(currentWeatherData.locationName);
        conditionTextLabel.setText(resolveWeatherCodeDescription(currentWeatherData.weatherCode));
        currentConditionIcon.setWeatherCode(currentWeatherData.weatherCode);

        // Update units representation
        refreshUnitsDisplay();

        // Dynamically adjust system backgrounds matching actual local conditions
        updateDynamicSkies(currentWeatherData.weatherCode);

        // Draw sub-forecast lists
        for (int i = 0; i < 3; i++) {
            if (i < currentWeatherData.forecasts.size()) {
                ForecastDay dayModel = currentWeatherData.forecasts.get(i);
                forecastPanels[i].updateData(dayModel, isCelsius);
                forecastPanels[i].setVisible(true);
            } else {
                forecastPanels[i].setVisible(false);
            }
        }
        
        revalidate();
        repaint();
    }

    
    // Recalculates visual text strings based on metric toggle configurations.
    private void refreshUnitsDisplay() {
        if (currentWeatherData == null) return;

        if (isCelsius) {
            temperatureLabel.setText(String.format("%.1f°C", currentWeatherData.currentTempCelsius));
            humidityValLabel.setText(currentWeatherData.humidityPercentage + " %");
            windValLabel.setText(String.format("%.1f km/h", currentWeatherData.windSpeedKmh));
        } else {
            double tempF = (currentWeatherData.currentTempCelsius * 9.0 / 5.0) + 32.0;
            double speedMph = currentWeatherData.windSpeedKmh * 0.621371;
            temperatureLabel.setText(String.format("%.1f°F", tempF));
            humidityValLabel.setText(currentWeatherData.humidityPercentage + " %");
            windValLabel.setText(String.format("%.1f mph", speedMph));
        }

        // Propagate down to forecast items
        for (int i = 0; i < currentWeatherData.forecasts.size(); i++) {
            forecastPanels[i].refreshUnits(isCelsius);
        }
    }

    // Modifies background themes depending on time of day or atmospheric storms.
    private void updateDynamicSkies(int code) {
        // High level overrides: Storms block sunlight completely
        if (code >= 80 && code <= 99) {
            currentSkyTime = "Night"; // Storm sky matches dark deep gradients
        } else {
            // Read simulated systems or bind current local hours safely
            int localHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
            if (localHour >= 6 && localHour < 12) {
                currentSkyTime = "Morning";
            } else if (localHour >= 12 && localHour < 17) {
                currentSkyTime = "Afternoon";
            } else if (localHour >= 17 && localHour < 20) {
                currentSkyTime = "Evening";
            } else {
                currentSkyTime = "Night";
            }
        }
        skyOverrideSelector.setSelectedItem(currentSkyTime);
        backgroundPanel.repaint();
    }

    
    // Action handle executing conversions.
    private void changeUnitSystem(boolean metric) {
        isCelsius = metric;
        unitMetricBtn.setSelected(metric);
        unitImperialBtn.setSelected(!metric);
        
        // Repaint elements
        if (metric) {
            unitMetricBtn.setBackground(new Color(255,255,255,180));
            unitMetricBtn.setForeground(COLOR_TEXT_DARK);
            unitImperialBtn.setBackground(new Color(255,255,255,40));
            unitImperialBtn.setForeground(COLOR_TEXT_LIGHT);
        } else {
            unitImperialBtn.setBackground(new Color(255,255,255,180));
            unitImperialBtn.setForeground(COLOR_TEXT_DARK);
            unitMetricBtn.setBackground(new Color(255,255,255,40));
            unitMetricBtn.setForeground(COLOR_TEXT_LIGHT);
        }
        
        refreshUnitsDisplay();
    }

    
    // Logs successful lookups into local history panel arrays.
    
    private void appendHistoryLog(WeatherData data) {
        String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
        String itemLabel = String.format("[%s] %s (%.1f°C)", timestamp, data.locationName, data.currentTempCelsius);
        
        // Cache object map
        searchHistory.add(0, new SearchHistoryItem(data.locationName, data));
        
        // Push into visual frame component list
        historyListModel.insertElementAt(itemLabel, 0);
        if (historyListModel.size() > 10) {
            historyListModel.remove(10);
            searchHistory.remove(10);
        }
    }

    
    // Loads selected values out of local cache database.
    
    private void loadFromSelectedHistory() {
        int index = historyJList.getSelectedIndex();
        if (index == -1) {
            displayErrorPopup("No history item selected.");
            return;
        }

        SearchHistoryItem selected = searchHistory.get(index);
        searchInputField.setText(selected.queryAddress);
        currentWeatherData = selected.cachedData;
        renderWeatherData();
    }

    
    // Beautiful dialog box for user-friendly error representation.
    
    private void displayErrorPopup(String message) {
        JPanel errorPanel = new JPanel(new BorderLayout(10, 10));
        errorPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        errorPanel.setBackground(new Color(248, 215, 218));

        JLabel iconLabel = new JLabel("⚠️", JLabel.CENTER);
        iconLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        iconLabel.setForeground(new Color(114, 28, 36));

        JTextArea errorText = new JTextArea(message);
        errorText.setFont(new Font("SansSerif", Font.PLAIN, 13));
        errorText.setForeground(new Color(114, 28, 36));
        errorText.setOpaque(false);
        errorText.setEditable(false);
        errorText.setLineWrap(true);
        errorText.setWrapStyleWord(true);

        errorPanel.add(iconLabel, BorderLayout.WEST);
        errorPanel.add(errorText, BorderLayout.CENTER);

        JOptionPane.showMessageDialog(this, errorPanel, "Execution Interruption", JOptionPane.ERROR_MESSAGE);
    }

    // JSON REGEX EXTRACTOR HELPERS (Strict standard Java integration) - These functions are designed to be resilient against minor formatting changes and to target specific sections of the JSON to avoid key collisions with unit strings.
    private static String extractStringValue(String json, String key) {
        int keyIndex = json.indexOf("\"" + key + "\"");
        if (keyIndex == -1) return null;
        int colonIndex = json.indexOf(":", keyIndex);
        if (colonIndex == -1) return null;
        int startQuote = json.indexOf("\"", colonIndex);
        if (startQuote == -1) return null;
        int endQuote = json.indexOf("\"", startQuote + 1);
        if (endQuote == -1) return null;
        return json.substring(startQuote + 1, endQuote);
    }

    private static Double extractDoubleValue(String json, String key) {
        int keyIndex = json.indexOf("\"" + key + "\"");
        if (keyIndex == -1) return null;
        int colonIndex = json.indexOf(":", keyIndex);
        if (colonIndex == -1) return null;
        int commaIndex = json.indexOf(",", colonIndex);
        int braceIndex = json.indexOf("}", colonIndex);
        int bracketIndex = json.indexOf("]", colonIndex);
        
        int end = Math.min(commaIndex == -1 ? Integer.MAX_VALUE : commaIndex,
                  Math.min(braceIndex == -1 ? Integer.MAX_VALUE : braceIndex,
                           bracketIndex == -1 ? Integer.MAX_VALUE : bracketIndex));
        
        if (end == Integer.MAX_VALUE) return null;
        String valStr = json.substring(colonIndex + 1, end).trim();
        valStr = valStr.replaceAll("[\\}\\]]", "").trim();
        // Remove trailing quotes if found
        valStr = valStr.replaceAll("\"", "").trim();
        try {
            return Double.parseDouble(valStr);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    //Data representation & Components)

    //  Custom gradient rendering panel that draws sky environments based on simulated time.
    private class GradientPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color topColor;
            Color bottomColor;

            switch (currentSkyTime) {
                case "Morning":
                    topColor = new Color(255, 126, 95);    // Sunrise warm orange
                    bottomColor = new Color(254, 180, 123); // Golden glow
                    break;
                case "Evening":
                    topColor = new Color(74, 86, 157);    // Sunset Indigo
                    bottomColor = new Color(220, 121, 121); // Dark coral pink
                    break;
                case "Night":
                    topColor = new Color(15, 32, 67);     // Deep midnight space blue
                    bottomColor = new Color(40, 58, 90);   // Dull navy blue
                    break;
                case "Afternoon":
                default:
                    topColor = new Color(33, 147, 176);    // Clear Day Cyan
                    bottomColor = new Color(109, 213, 237); // Ocean sky blue
                    break;
            }

            // Draw primary gradient background
            GradientPaint skyPaint = new GradientPaint(0, 0, topColor, 0, getHeight(), bottomColor);
            g2.setPaint(skyPaint);
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Add animated custom elements like stars for night sky
            if ("Night".equals(currentSkyTime)) {
                g2.setColor(new Color(255, 255, 255, 180));
                // Paint scattered small vector stars
                int[] starX = {50, 180, 320, 480, 620, 780, 850, 120, 240, 550, 710, 880};
                int[] starY = {60, 40, 110, 70, 120, 50, 150, 220, 180, 210, 250, 270};
                for (int i = 0; i < starX.length; i++) {
                    int size = (i % 2 == 0) ? 3 : 2;
                    g2.fillOval(starX[i] % getWidth(), starY[i] % getHeight(), size, size);
                }
            }

            g2.dispose();
        }
    }

    // Vector Graphics engine rendering beautiful scalable weather symbols.
    private static class VectorWeatherIcon extends JComponent {
        private int wmoCode = 0;
        private final int renderSize;

        public VectorWeatherIcon(int initialCode, int renderSize) {
            this.wmoCode = initialCode;
            this.renderSize = renderSize;
            setPreferredSize(new Dimension(renderSize, renderSize));
        }

        public void setWeatherCode(int code) {
            this.wmoCode = code;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int x = (getWidth() - renderSize) / 2;
            int y = (getHeight() - renderSize) / 2;

            if (wmoCode == 0) {
                // Render Glow Sun symbol
                g2.setColor(new Color(253, 224, 71, 100)); // Outer Sun Halo
                g2.fillOval(x + 10, y + 10, renderSize - 20, renderSize - 20);
                
                g2.setColor(new Color(234, 179, 8)); // Main core
                g2.fillOval(x + 25, y + 25, renderSize - 50, renderSize - 50);

                // Draw simple procedural solar beams
                g2.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = x + renderSize / 2;
                int cy = y + renderSize / 2;
                int lenOuter = renderSize / 2 - 5;
                int lenInner = renderSize / 2 - 20;

                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4;
                    int x1 = (int) (cx + Math.cos(angle) * lenInner);
                    int y1 = (int) (cy + Math.sin(angle) * lenInner);
                    int x2 = (int) (cx + Math.cos(angle) * lenOuter);
                    int y2 = (int) (cy + Math.sin(angle) * lenOuter);
                    g2.drawLine(x1, y1, x2, y2);
                }
            } else if (wmoCode >= 1 && wmoCode <= 3) {
                // Render Partly Cloudy
                drawSunSymbol(g2, x + 15, y + 15, renderSize - 40);
                drawCloudSymbol(g2, x + 30, y + 35, renderSize - 40, new Color(255, 255, 255, 230));
            } else if (wmoCode >= 51 && wmoCode <= 67) {
                // Rainy Weather Symbol
                drawCloudSymbol(g2, x + 20, y + 15, renderSize - 40, new Color(180, 190, 210));
                g2.setColor(new Color(56, 189, 248)); // Rain drops
                g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(x + 40, y + 80, x + 35, y + 100);
                g2.drawLine(x + 60, y + 80, x + 55, y + 100);
                g2.drawLine(x + 80, y + 80, x + 75, y + 100);
            } else if (wmoCode >= 71 && wmoCode <= 77) {
                // Snow flakes symbols
                drawCloudSymbol(g2, x + 20, y + 15, renderSize - 40, new Color(240, 240, 240));
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 22));
                g2.drawString("*", x + 40, y + 95);
                g2.drawString("*", x + 65, y + 95);
            } else if (wmoCode >= 95 && wmoCode <= 99) {
                // Heavy Thunderstorm Lightning
                drawCloudSymbol(g2, x + 20, y + 15, renderSize - 40, new Color(100, 110, 130));
                // Draw Yellow lightning bolt vector path
                g2.setColor(new Color(250, 204, 21));
                Path2D lightning = new Path2D.Double();
                lightning.moveTo(x + 60, y + 75);
                lightning.lineTo(x + 45, y + 95);
                lightning.lineTo(x + 55, y + 95);
                lightning.lineTo(x + 40, y + 115);
                lightning.lineTo(x + 70, y + 90);
                lightning.lineTo(x + 60, y + 90);
                lightning.closePath();
                g2.fill(lightning);
            } else {
                // Fallback default Overcast Cloud symbol
                drawCloudSymbol(g2, x + 15, y + 20, renderSize - 30, new Color(220, 225, 230));
            }

            g2.dispose();
        }

        private void drawSunSymbol(Graphics2D g2, int x, int y, int size) {
            g2.setColor(new Color(234, 179, 8));
            g2.fillOval(x + 5, y + 5, size - 10, size - 10);
        }

        private void drawCloudSymbol(Graphics2D g2, int x, int y, int size, Color cloudColor) {
            g2.setColor(cloudColor);
            // Draw overlapping composite circles forming cloud puff
            g2.fillOval(x + 10, y + 25, size / 2, size / 2);
            g2.fillOval(x + 25, y + 10, (int) (size / 1.5), (int) (size / 1.5));
            g2.fillOval(x + 55, y + 25, size / 2, size / 2);
            g2.fillRect(x + 25, y + size / 2, size / 2 + 15, size / 4 + 5);
        }
    }


    // Visual Panel illustrating forecast details for secondary days.
    private class ForecastPanel extends JPanel {
        private final JLabel dayLabel;
        private final VectorWeatherIcon icon;
        private final JLabel tempLabel;
        private ForecastDay data = null;

        public ForecastPanel() {
            setOpaque(false);
            setLayout(new BorderLayout(5, 5));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(255, 255, 255, 50), 1, true),
                    BorderFactory.createEmptyBorder(10, 10, 10, 10)
            ));

            dayLabel = new JLabel("Day", JLabel.CENTER);
            dayLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
            dayLabel.setForeground(COLOR_TEXT_LIGHT);
            add(dayLabel, BorderLayout.NORTH);

            icon = new VectorWeatherIcon(0, 48);
            add(icon, BorderLayout.CENTER);

            tempLabel = new JLabel("High/Low", JLabel.CENTER);
            tempLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            tempLabel.setForeground(COLOR_TEXT_LIGHT);
            add(tempLabel, BorderLayout.SOUTH);
        }

        public void updateData(ForecastDay data, boolean showCelsius) {
            this.data = data;
            
            String labelText = "Day " + data.dayIndex;
            if (data.dayIndex == 1) labelText = "Tomorrow";
            else if (data.dayIndex == 2) labelText = "In 2 Days";
            else if (data.dayIndex == 3) labelText = "In 3 Days";
            
            dayLabel.setText(labelText);
            icon.setWeatherCode(data.weatherCode);
            refreshUnits(showCelsius);
        }

        public void refreshUnits(boolean showCelsius) {
            if (this.data == null) return;
            if (showCelsius) {
                tempLabel.setText(String.format("%.1f°C / %.1f°C", data.maxTempCelsius, data.minTempCelsius));
            } else {
                double maxF = (data.maxTempCelsius * 9.0 / 5.0) + 32.0;
                double minF = (data.minTempCelsius * 9.0 / 5.0) + 32.0;
                tempLabel.setText(String.format("%.1f°F / %.1f°F", maxF, minF));
            }
        }
    }

    // STRUCTURAL MODEL DEFINITIONS 
    
    private static class WeatherData {
        public String locationName;
        public double currentTempCelsius;
        public int humidityPercentage;
        public double windSpeedKmh;
        public int weatherCode;
        public List<ForecastDay> forecasts;
    }

    private static class ForecastDay {
        public int dayIndex;
        public int weatherCode;
        public double maxTempCelsius;
        public double minTempCelsius;
    }

    private static class SearchHistoryItem {
        public final String queryAddress;
        public final WeatherData cachedData;

        public SearchHistoryItem(String query, WeatherData data) {
            this.queryAddress = query;
            this.cachedData = data;
        }
    }

    
    //  Static Entry Main Method. Instantiates and displays application immediately.
    
    public static void main(String[] args) {
        // Enforce modern Swing Flat look and feels across components
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            WeatherApp app = new WeatherApp();
            app.setVisible(true);
        });
    }
}