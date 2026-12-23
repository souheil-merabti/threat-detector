package gui;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

import engine.FailSafeEngine;
import engine.ThreatEngine;
import engine.UrlRuleEngine;
import message.MessageRuleEngine;
import model.CsvRow;
import model.InputType;
import model.RiskLevel;
import model.ScanResult;
import service.ConcurrentBatchScanService;
import service.CsvLoader;


public class MainWindow extends JFrame {

    private static final long serialVersionUID = 1L;

   
    private final transient ThreatEngine urlEngine =
            new FailSafeEngine(new UrlRuleEngine(), InputType.URL);
    private final transient ThreatEngine messageEngine =
            new FailSafeEngine(new MessageRuleEngine(), InputType.MESSAGE);
    // Sprint 2: the batch scan runs on a thread pool (see
    // ConcurrentBatchScanService). The single check stays as in Sprint 1.
    private final transient ConcurrentBatchScanService batchService =
            new ConcurrentBatchScanService(urlEngine, messageEngine);

  
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pagePanel = new JPanel(pageLayout);

    private final SideNavButton navSingle = new SideNavButton(
            "Single check", IconFactory.search(UiTheme.SIDEBAR_TEXT, 18));
    private final SideNavButton navBatch = new SideNavButton(
            "Batch CSV", IconFactory.table(UiTheme.SIDEBAR_TEXT, 18));

    private final JLabel pageTitle = UiTheme.sectionTitle("Single check");
    private final JLabel pageSubtitle = UiTheme.muted(
            "Analyze one URL or one message with local rules.");
    private final JLabel statusLabel = new JLabel("Ready");


    private final FlatButton urlTypeButton =
            new FlatButton("URL", FlatButton.Style.SECONDARY);
    private final FlatButton messageTypeButton =
            new FlatButton("Message", FlatButton.Style.SECONDARY);
    private InputType selectedType = InputType.URL;

    private final PlaceholderTextArea inputArea = new PlaceholderTextArea(
            "Paste a URL (https://example.com/login) or a suspicious message here...", 4, 50);
    private final JLabel charCountLabel = UiTheme.muted("0 characters");

    private final FlatButton scanButton =
            new FlatButton("Check now", FlatButton.Style.PRIMARY);
    private final FlatButton clearButton =
            new FlatButton("Clear", FlatButton.Style.SECONDARY);
    private final JProgressBar singleProgress = new JProgressBar();

    private final RoundedPanel verdictPanel =
            new RoundedPanel(new BorderLayout(16, 4), 16);
    private final JLabel verdictIconLabel =
            new JLabel(IconFactory.shield(Color.WHITE, 34));
    private final JLabel verdictLabel = new JLabel("NO CHECK YET");
    private final JLabel verdictHint =
            new JLabel("Type something above, then press Check now");
    private final RiskMeter riskMeter = new RiskMeter();
    private final ReasonList reasonList = new ReasonList();

   
    private final DefaultTableModel batchModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final ResultTable batchTable;

    private final JProgressBar batchProgress = new JProgressBar();
    private final JLabel batchFileLabel = new JLabel("No file loaded yet");
    private final JLabel batchSummaryLabel = UiTheme.muted("0 / 0 checked");

    private final JLabel statTotal = new JLabel("0");
    private final JLabel statChecked = new JLabel("0");
    private final JLabel statMatches = new JLabel("0");
    private final JLabel statDifferent = new JLabel("0");

    private final FlatButton loadCsvButton =
            new FlatButton("Load CSV file", FlatButton.Style.PRIMARY);
    private final FlatButton startBatchButton =
            new FlatButton("Start scan", FlatButton.Style.PRIMARY);
    private final FlatButton cancelBatchButton =
            new FlatButton("Cancel", FlatButton.Style.SECONDARY);
    private final JSpinner threadSpinner = new JSpinner(
            new SpinnerNumberModel(
                    Math.max(1, Runtime.getRuntime().availableProcessors()),
                    1, 64, 1));

    private final transient List<CsvRow> batchRows = new ArrayList<>();
    private final transient List<ScanResult> batchResults = new ArrayList<>();
    private boolean batchRunning;
    private long batchStartTime;
    // Running counters for the statistic cards. Counting all results
    // again for every finished row would be O(n^2) and would make the
    // GUI lag far behind the worker threads on big CSV files.
    private int batchCheckedCount;
    private int batchMatchCount;

 
    public MainWindow() {
        setTitle("Threat Detector - URL and Message Scanner");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        batchModel.setColumnIdentifiers(new Object[] {
                "#", "Type", "Content", "Expected", "Actual", "Match", "Status"
        });
        batchTable = new ResultTable(batchModel, 4, 5, 2);
        setColumnWidths();

        setContentPane(buildRoot());
        connectActions();

        setSize(1200, 780);
        setMinimumSize(new Dimension(1000, 660));
        setLocationRelativeTo(null);

        navSingle.setActive(true);
        urlTypeButton.setActive(true);
        setReadyResult();

        scanButton.setIcon(IconFactory.search(Color.WHITE, 16));
        scanButton.setIconTextGap(10);
        loadCsvButton.setIcon(IconFactory.upload(Color.WHITE, 16));
        loadCsvButton.setIconTextGap(10);
        startBatchButton.setIcon(IconFactory.play(Color.WHITE, 14));
        startBatchButton.setIconTextGap(10);
    }

    // ------------------------------------------------------------------
    // Building the window
    // ------------------------------------------------------------------
    private JPanel buildRoot() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BACKGROUND);
        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(UiTheme.BACKGROUND);
        main.add(buildTopBar(), BorderLayout.NORTH);

        pagePanel.setBackground(UiTheme.BACKGROUND);
        pagePanel.add(buildSinglePage(), "single");
        pagePanel.add(buildBatchPage(), "batch");
        main.add(UiTheme.pageScroll(pagePanel), BorderLayout.CENTER);
        main.add(buildStatusBar(), BorderLayout.SOUTH);

        root.add(main, BorderLayout.CENTER);
        return root;
    }

    /** The dark navigation bar on the left. */
    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, UiTheme.SIDEBAR_TOP,
                        0, getHeight(), UiTheme.SIDEBAR_BOTTOM));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(244, 0));
        sidebar.setBorder(new MatteBorder(0, 0, 0, 1, new Color(0x1E293B)));

        // Logo.
        JPanel logo = new JPanel(new BorderLayout(12, 0));
        logo.setOpaque(false);
        logo.setBorder(new EmptyBorder(28, 22, 30, 18));
        JLabel logoIcon = new JLabel(IconFactory.shield(UiTheme.CYAN, 36));
        JPanel logoText = new JPanel();
        logoText.setOpaque(false);
        logoText.setLayout(new BoxLayout(logoText, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("THREAT DETECTOR");
        name.setFont(UiTheme.FONT_BOLD.deriveFont(Font.BOLD, 13f));
        name.setForeground(Color.WHITE);
        JLabel version = new JLabel("Security analysis tool");
        version.setFont(UiTheme.FONT_SMALL);
        version.setForeground(UiTheme.SIDEBAR_TEXT);
        logoText.add(name);
        logoText.add(Box.createVerticalStrut(3));
        logoText.add(version);
        logo.add(logoIcon, BorderLayout.WEST);
        logo.add(logoText, BorderLayout.CENTER);

        // Menu.
        JPanel menu = new JPanel();
        menu.setOpaque(false);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(new EmptyBorder(6, 8, 0, 8));

        JLabel menuCaption = UiTheme.caption("WORKSPACE");
        menuCaption.setForeground(new Color(0x64748B));
        menuCaption.setBorder(new EmptyBorder(0, 22, 12, 0));
        menuCaption.setAlignmentX(LEFT_ALIGNMENT);
        menu.add(menuCaption);

        navSingle.setAlignmentX(LEFT_ALIGNMENT);
        navBatch.setAlignmentX(LEFT_ALIGNMENT);
        menu.add(navSingle);
        menu.add(Box.createVerticalStrut(6));
        menu.add(navBatch);

        // Footer.
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(new EmptyBorder(0, 22, 24, 18));
        JLabel footerTitle = UiTheme.caption("LOCAL RULES ENGINE");
        footerTitle.setForeground(new Color(0x64748B));
        JLabel footerSub = new JLabel("No internet needed");
        footerSub.setFont(UiTheme.FONT_SMALL);
        footerSub.setForeground(new Color(0x64748B));
        footer.add(footerTitle);
        footer.add(Box.createVerticalStrut(4));
        footer.add(footerSub);

        sidebar.add(logo, BorderLayout.NORTH);
        sidebar.add(menu, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    /** The white bar at the top with the page title. */
    private JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(20, 30, 20, 30)));

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(pageTitle);
        texts.add(Box.createVerticalStrut(5));
        texts.add(pageSubtitle);

        RoundedPanel pill = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 8, 0), 16);
        pill.setFill(UiTheme.ACCENT_LIGHT);
        pill.setBorder(new EmptyBorder(8, 14, 8, 14));
        JLabel dot = new JLabel(IconFactory.dot(UiTheme.LOW, 8));
        JLabel pillText = new JLabel("Engine ready");
        pillText.setFont(UiTheme.FONT_SMALL);
        pillText.setForeground(UiTheme.ACCENT_DARK);
        pill.add(dot);
        pill.add(pillText);

        top.add(texts, BorderLayout.WEST);
        top.add(pill, BorderLayout.EAST);
        return top;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(0xE9EDF5));
        bar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                new EmptyBorder(7, 30, 7, 30)));

        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.MUTED);

        JLabel engineName = new JLabel("Threat Detector  -  Sprint 2");
        engineName.setFont(UiTheme.FONT_SMALL);
        engineName.setForeground(UiTheme.MUTED);

        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(engineName, BorderLayout.EAST);
        return bar;
    }

    // ---- Page 1 --------------------------------------------------------
    private JPanel buildSinglePage() {
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(UiTheme.BACKGROUND);
        page.setBorder(new EmptyBorder(26, 30, 30, 30));

        JPanel inputCard = buildInputCard();
        inputCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel resultCard = buildResultCard();
        resultCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        page.add(inputCard);
        page.add(Box.createVerticalStrut(18));
        page.add(resultCard);
        page.add(Box.createVerticalGlue());
        return page;
    }

    private JPanel buildInputCard() {
        RoundedPanel card = UiTheme.card(new BorderLayout());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JPanel heading = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        heading.setOpaque(false);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(new JLabel(IconFactory.shield(UiTheme.ACCENT, 22)));
        heading.add(UiTheme.sectionTitle("Check one item"));
        heading.add(Box.createHorizontalStrut(8));
        heading.add(UiTheme.caption("Single analysis"));

        JPanel typeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        typeRow.setOpaque(false);
        typeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        typeRow.add(UiTheme.caption("Input type"));
        typeRow.add(Box.createHorizontalStrut(4));
        urlTypeButton.setPreferredSize(new Dimension(92, 34));
        messageTypeButton.setPreferredSize(new Dimension(110, 34));
        typeRow.add(urlTypeButton);
        typeRow.add(messageTypeButton);

        inputArea.setLineWrap(true);
        inputArea.setWrapStyleWord(true);
        inputArea.setBorder(new EmptyBorder(12, 14, 12, 14));
        inputArea.setBackground(new Color(0xFBFCFE));
        inputArea.setForeground(UiTheme.TEXT);
        inputArea.setCaretColor(UiTheme.ACCENT);
        inputArea.setFont(UiTheme.FONT);

        JScrollPane inputScroll = UiTheme.scroll(inputArea);
        inputScroll.setPreferredSize(new Dimension(100, 118));
        inputScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118));
        inputScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        inputArea.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                updateCharCount();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                updateCharCount();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                updateCharCount();
            }
        });

        singleProgress.setIndeterminate(true);
        singleProgress.setBorderPainted(false);
        singleProgress.setPreferredSize(new Dimension(100, 6));
        singleProgress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
        singleProgress.setAlignmentX(Component.LEFT_ALIGNMENT);
        singleProgress.setVisible(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(clearButton);
        buttons.add(scanButton);

        JPanel bottomRow = new JPanel(new BorderLayout(10, 0));
        bottomRow.setOpaque(false);
        bottomRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottomRow.add(charCountLabel, BorderLayout.WEST);
        bottomRow.add(buttons, BorderLayout.EAST);

        card.add(heading);
        card.add(Box.createVerticalStrut(14));
        card.add(typeRow);
        card.add(Box.createVerticalStrut(12));
        card.add(inputScroll);
        card.add(Box.createVerticalStrut(8));
        card.add(singleProgress);
        card.add(Box.createVerticalStrut(8));
        card.add(bottomRow);
        card.add(Box.createVerticalGlue());
        return card;
    }

    private JPanel buildResultCard() {
        RoundedPanel card = UiTheme.card(new BorderLayout());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(UiTheme.sectionTitle("Analysis result"), BorderLayout.WEST);
        heading.add(UiTheme.caption("Rule based assessment"), BorderLayout.EAST);

        verdictPanel.setFill(UiTheme.NOT_VERIFIED);
        verdictPanel.setBorder(new EmptyBorder(18, 22, 18, 22));
        verdictPanel.setPreferredSize(new Dimension(100, 96));
        verdictPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        verdictPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        verdictLabel.setFont(UiTheme.FONT_HERO);
        verdictLabel.setForeground(Color.WHITE);
        verdictHint.setFont(UiTheme.FONT_SMALL);
        verdictHint.setForeground(new Color(0xE2E8F0));
        center.add(verdictLabel);
        center.add(Box.createVerticalStrut(4));
        center.add(verdictHint);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        JLabel meterCaption = UiTheme.caption("Risk meter");
        meterCaption.setForeground(new Color(0xE2E8F0));
        right.add(meterCaption);
        right.add(Box.createVerticalStrut(8));
        right.add(riskMeter);

        verdictPanel.add(verdictIconLabel, BorderLayout.WEST);
        verdictPanel.add(center, BorderLayout.CENTER);
        verdictPanel.add(right, BorderLayout.EAST);

        JPanel reasonsHeader = new JPanel(new BorderLayout());
        reasonsHeader.setOpaque(false);
        reasonsHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        reasonsHeader.add(UiTheme.caption("Why this result"), BorderLayout.WEST);

        JScrollPane reasonsScroll = UiTheme.scroll(reasonList);
        reasonsScroll.setBorder(null);
        reasonsScroll.setPreferredSize(new Dimension(100, 168));
        reasonsScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 168));
        reasonsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(heading);
        card.add(Box.createVerticalStrut(14));
        card.add(verdictPanel);
        card.add(Box.createVerticalStrut(14));
        card.add(reasonsHeader);
        card.add(Box.createVerticalStrut(6));
        card.add(reasonsScroll);
        card.add(Box.createVerticalGlue());
        return card;
    }

    // ---- Page 2 --------------------------------------------------------
    private JPanel buildBatchPage() {
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(UiTheme.BACKGROUND);
        page.setBorder(new EmptyBorder(26, 30, 30, 30));

        // Four statistic cards.
        JPanel stats = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        stats.setOpaque(false);
        stats.add(statCard("ROWS", statTotal, UiTheme.ACCENT));
        stats.add(statCard("CHECKED", statChecked, UiTheme.ACCENT_DARK));
        stats.add(statCard("MATCHES", statMatches, UiTheme.LOW));
        stats.add(statCard("DIFFERENT", statDifferent, UiTheme.HIGH));
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        page.add(stats);
        page.add(Box.createVerticalStrut(18));

        // Controls.
        RoundedPanel controls = UiTheme.card(new BorderLayout(0, 14));
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(UiTheme.sectionTitle("CSV batch analysis"), BorderLayout.WEST);
        batchFileLabel.setFont(UiTheme.FONT_SMALL);
        batchFileLabel.setForeground(UiTheme.MUTED);
        titleRow.add(batchFileLabel, BorderLayout.EAST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(loadCsvButton);
        buttons.add(startBatchButton);
        buttons.add(cancelBatchButton);
        buttons.add(UiTheme.muted("Threads:"));
        threadSpinner.setPreferredSize(new Dimension(64, 34));
        buttons.add(threadSpinner);
        startBatchButton.setEnabled(false);
        cancelBatchButton.setEnabled(false);

        batchProgress.setMinimum(0);
        batchProgress.setMaximum(100);
        batchProgress.setStringPainted(false);
        batchProgress.setBorderPainted(false);
        batchProgress.setPreferredSize(new Dimension(100, 12));

        JPanel progressRow = new JPanel(new BorderLayout(14, 0));
        progressRow.setOpaque(false);
        progressRow.add(batchProgress, BorderLayout.CENTER);
        progressRow.add(batchSummaryLabel, BorderLayout.EAST);

        controls.add(titleRow, BorderLayout.NORTH);
        controls.add(buttons, BorderLayout.CENTER);
        controls.add(progressRow, BorderLayout.SOUTH);
        controls.setAlignmentX(Component.LEFT_ALIGNMENT);
        page.add(controls);
        page.add(Box.createVerticalStrut(18));

        // Table.
        RoundedPanel tableCard = UiTheme.card(new BorderLayout(0, 12));
        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);
        tableHeader.add(UiTheme.sectionTitle("Evaluation results"), BorderLayout.WEST);
        tableHeader.add(UiTheme.muted(
                "Expected vs Actual. A tick means they match."), BorderLayout.EAST);

        JScrollPane tableScroll = UiTheme.scroll(batchTable);
        tableScroll.setBorder(null);
        tableScroll.setPreferredSize(new Dimension(100, 290));

        tableCard.add(tableHeader, BorderLayout.NORTH);
        tableCard.add(tableScroll, BorderLayout.CENTER);
        tableCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        page.add(tableCard);
        page.add(Box.createVerticalGlue());
        return page;
    }

    /** Builds one small statistic box. */
    private JPanel statCard(String caption, JLabel number, Color accent) {
        RoundedPanel card = UiTheme.smallCard(new BorderLayout());
        card.setPreferredSize(new Dimension(184, 78));
        number.setFont(UiTheme.FONT_TITLE.deriveFont(Font.BOLD, 22f));
        number.setForeground(accent);
        JLabel cap = UiTheme.caption(caption);
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(number);
        left.add(Box.createVerticalStrut(2));
        left.add(cap);
        card.add(left, BorderLayout.WEST);
        card.add(new JLabel(IconFactory.dot(accent, 10)), BorderLayout.EAST);
        return card;
    }

    private void setColumnWidths() {
        batchTable.setColumnWidth(0, 50);
        batchTable.setColumnWidth(1, 90);
        batchTable.setColumnWidth(2, 360);
        batchTable.setColumnWidth(3, 120);
        batchTable.setColumnWidth(4, 120);
        batchTable.setColumnWidth(5, 80);
        batchTable.setColumnWidth(6, 110);
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------
    private void connectActions() {
        scanButton.addActionListener(e -> onScan());
        clearButton.addActionListener(e -> onClear());
        loadCsvButton.addActionListener(e -> onLoadCsv());
        startBatchButton.addActionListener(e -> onStartBatch());
        cancelBatchButton.addActionListener(e -> onCancelBatch());

        navSingle.addActionListener(e -> {
            showPage("single", navSingle);
            pageTitle.setText("Single check");
            pageSubtitle.setText("Analyze one URL or one message with local rules.");
        });
        navBatch.addActionListener(e -> {
            showPage("batch", navBatch);
            pageTitle.setText("Batch CSV");
            pageSubtitle.setText("Load a CSV file and check every row in parallel.");
        });

        urlTypeButton.addActionListener(e -> setSelectedType(InputType.URL));
        messageTypeButton.addActionListener(e -> setSelectedType(InputType.MESSAGE));
    }

    private void showPage(String page, SideNavButton selected) {
        pageLayout.show(pagePanel, page);
        navSingle.setActive(selected == navSingle);
        navBatch.setActive(selected == navBatch);
    }

    private void setSelectedType(InputType type) {
        selectedType = type;
        urlTypeButton.setActive(type == InputType.URL);
        messageTypeButton.setActive(type == InputType.MESSAGE);
    }

    private void updateCharCount() {
        int count = inputArea.getText().length();
        charCountLabel.setText(count + (count == 1 ? " character" : " characters"));
    }

    /** Resets the result card to its empty state. */
    private void setReadyResult() {
        verdictPanel.setFill(UiTheme.NOT_VERIFIED);
        verdictIconLabel.setIcon(IconFactory.shield(Color.WHITE, 34));
        verdictLabel.setText("NO CHECK YET");
        verdictHint.setText("Type something above, then press Check now");
        riskMeter.setLevel(RiskLevel.NOT_VERIFIED);
        reasonList.setReasons(null, RiskLevel.NOT_VERIFIED);
    }

    private void onScan() {
        String text = inputArea.getText();

        if (text.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please type a URL or a message first.",
                    "Empty input", JOptionPane.WARNING_MESSAGE);
            inputArea.requestFocusInWindow();
            return;
        }

        final InputType type = selectedType;
        final ThreatEngine engine = (type == InputType.MESSAGE)
                ? messageEngine
                : urlEngine;
        final String input = text.trim();

        scanButton.setEnabled(false);
        verdictPanel.setFill(UiTheme.ACCENT);
        verdictIconLabel.setIcon(IconFactory.shield(Color.WHITE, 34));
        verdictLabel.setText("CHECKING...");
        verdictHint.setText("Please wait - the rules are running");
        riskMeter.setLevel(RiskLevel.NOT_VERIFIED);
        reasonList.setReasons(null, RiskLevel.NOT_VERIFIED);
        singleProgress.setVisible(true);
        setStatus("Checking one item...");

        new SwingWorker<ScanResult, Void>() {
            @Override
            protected ScanResult doInBackground() {
                try {
                    ScanResult result = engine.analyze(input);
                    return (result == null)
                            ? ScanResult.notVerified(input, type, "No result was produced")
                            : result;
                } catch (Exception e) {
                    return ScanResult.notVerified(input, type,
                            "Unexpected error: " + e.getClass().getSimpleName());
                }
            }

            @Override
            protected void done() {
                ScanResult result;
                try {
                    result = get();
                } catch (Exception e) {
                    result = ScanResult.notVerified(input, type,
                            "The check could not be finished");
                }
                showResult(result);
                singleProgress.setVisible(false);
                scanButton.setEnabled(true);
                setStatus("Check finished - " + result.getRiskLevel().getLabel());
            }
        }.execute();
    }

    private void showResult(ScanResult result) {
        RiskLevel level = result.getRiskLevel();

        verdictPanel.setFill(UiTheme.colorFor(level));
        verdictLabel.setText(level.getLabel().toUpperCase());

        if (level == RiskLevel.LOW) {
            verdictIconLabel.setIcon(IconFactory.check(Color.WHITE, 34));
            verdictHint.setText("No strong danger sign was found");
        } else if (level == RiskLevel.HIGH) {
            verdictIconLabel.setIcon(IconFactory.cross(Color.WHITE, 34));
            verdictHint.setText("Dangerous signs were found - do not trust it");
        } else if (level == RiskLevel.MEDIUM) {
            verdictIconLabel.setIcon(IconFactory.shield(Color.WHITE, 34));
            verdictHint.setText("Some suspicious signs were found - be careful");
        } else {
            verdictIconLabel.setIcon(IconFactory.shield(Color.WHITE, 34));
            verdictHint.setText("The item could not be checked - do not assume it is safe");
        }

        riskMeter.setLevel(level);
        reasonList.setReasons(result.getReasons(), level);
    }

    private void onClear() {
        inputArea.setText("");
        setReadyResult();
        inputArea.requestFocusInWindow();
        setStatus("Ready");
    }

    // ---- Batch ---------------------------------------------------------
    private void onLoadCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a CSV file");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files (*.csv)", "csv"));

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        loadCsvFile(chooser.getSelectedFile());
    }

    private void loadCsvFile(File file) {
        try {
            List<CsvRow> rows = CsvLoader.load(file);

            if (rows.isEmpty()) {
                showInfo("Empty file", "The CSV file has no data rows.");
                return;
            }

            batchRows.clear();
            batchRows.addAll(rows);
            batchResults.clear();
            for (int i = 0; i < rows.size(); i++) {
                batchResults.add(null);
            }

            batchModel.setRowCount(0);
            for (int i = 0; i < rows.size(); i++) {
                CsvRow row = rows.get(i);
                batchModel.addRow(new Object[] {
                        i + 1,
                        typeText(row.getType()),
                        displayContent(row.getContent()),
                        expectedText(row),
                        "",
                        "",
                        "Waiting"
                });
            }

            batchCheckedCount = 0;
            batchMatchCount = 0;
            batchFileLabel.setText(file.getName() + "  -  " + rows.size() + " rows");
            batchProgress.setMaximum(rows.size());
            batchProgress.setValue(0);
            batchSummaryLabel.setText("0 / " + rows.size() + " checked");
            startBatchButton.setEnabled(true);
            updateStats();

            setStatus("Loaded " + rows.size() + " rows from " + file.getName());

        } catch (IOException e) {
            showError("File error",
                    "The CSV file could not be read.\n\n" + e.getMessage());
            setStatus("Could not load the CSV file.");
        }
    }

    private void onStartBatch() {
        if (batchRunning) {
            return;
        }
        if (batchRows.isEmpty()) {
            showInfo("No data", "Load a CSV file first.");
            return;
        }

        batchRunning = true;
        batchStartTime = System.currentTimeMillis();
        final int threadCount = (Integer) threadSpinner.getValue();

        loadCsvButton.setEnabled(false);
        startBatchButton.setEnabled(false);
        cancelBatchButton.setEnabled(true);
        threadSpinner.setEnabled(false);
        batchProgress.setMaximum(batchRows.size());
        batchProgress.setValue(0);
        batchSummaryLabel.setText("Starting with " + threadCount + " threads...");

        batchCheckedCount = 0;
        batchMatchCount = 0;
        for (int i = 0; i < batchRows.size(); i++) {
            batchResults.set(i, null);
            batchModel.setValueAt("", i, 4);
            batchModel.setValueAt("", i, 5);
            batchModel.setValueAt("Waiting", i, 6);
        }
        updateStats();

        final List<CsvRow> rowsCopy = new ArrayList<>(batchRows);

        // The scan itself runs on the service's thread pool. This
        // SwingWorker only forwards the events: publish() is called
        // from worker threads, process() runs on the EDT, which is the
        // only thread allowed to touch Swing components.
        new SwingWorker<Void, BatchEvent>() {
            @Override
            protected Void doInBackground() {
                batchService.scanAll(rowsCopy, threadCount,
                        new ConcurrentBatchScanService.Listener() {
                            @Override
                            public void onStart(int index) {
                                publish(BatchEvent.started(index));
                            }

                            @Override
                            public void onResult(int index, ScanResult result,
                                                 int done, int total) {
                                publish(new BatchEvent(index, result, done, total));
                            }
                        });
                return null;
            }

            @Override
            protected void process(List<BatchEvent> events) {
                for (BatchEvent event : events) {
                    if (event.result == null) {
                        batchModel.setValueAt("Running", event.index, 6);
                    } else {
                        applyBatchResult(event);
                    }
                }
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (Exception e) {
                    setStatus("The batch scan was interrupted.");
                }

                batchProgress.setValue(batchRows.size());
                batchRunning = false;
                loadCsvButton.setEnabled(true);
                startBatchButton.setEnabled(true);
                cancelBatchButton.setEnabled(false);
                threadSpinner.setEnabled(true);

                int matches = countMatches();
                double seconds = (System.currentTimeMillis() - batchStartTime) / 1000.0;
                double perSecond = (seconds > 0)
                        ? batchRows.size() / seconds : batchRows.size();
                String summary = String.format(
                        "%d rows - %d match the CSV - %.2f s - %.0f rows/s - %d threads",
                        batchRows.size(), matches, seconds, perSecond, threadCount);
                batchSummaryLabel.setText(summary);
                setStatus(batchService.isCancelled()
                        ? "Batch scan cancelled. Unfinished rows are Not Verified."
                        : "Batch scan finished. " + summary);
            }
        }.execute();
    }

    /** Non-blocking cancellation: the button returns immediately. */
    private void onCancelBatch() {
        if (!batchRunning) {
            return;
        }
        cancelBatchButton.setEnabled(false);
        setStatus("Cancelling...");
        batchService.cancel();
    }

    private void applyBatchResult(BatchEvent event) {
        if (event.index < 0 || event.index >= batchRows.size()) {
            return;
        }

        if (batchResults.get(event.index) == null) {
            batchCheckedCount++;
            if (batchRows.get(event.index).getExpected()
                    == event.result.getRiskLevel()) {
                batchMatchCount++;
            }
        }
        batchResults.set(event.index, event.result);
        batchModel.setValueAt(event.result.getRiskLevel().getLabel(), event.index, 4);
        batchModel.setValueAt(
                matchSymbol(batchRows.get(event.index).getExpected(),
                        event.result.getRiskLevel()),
                event.index, 5);
        boolean wasCancelled = event.result.getReasonsText()
                .contains("Cancelled by user");
        batchModel.setValueAt(wasCancelled ? "Cancelled" : "Done", event.index, 6);

        // Events from worker threads can arrive out of order, so the
        // bar must never move backwards.
        batchProgress.setValue(Math.max(batchProgress.getValue(), event.done));
        // Updating labels for every single row floods the EDT on big
        // files; every 50 rows (and at the end) is plenty for the eye.
        if (event.done % 50 == 0 || event.done == event.total) {
            batchSummaryLabel.setText(event.done + " / " + event.total + " checked");
            updateStats();
        }
    }

    /** Updates the four small statistic cards from the counters. */
    private void updateStats() {
        statTotal.setText(String.valueOf(batchRows.size()));
        statChecked.setText(String.valueOf(batchCheckedCount));
        statMatches.setText(String.valueOf(batchMatchCount));
        statDifferent.setText(String.valueOf(batchCheckedCount - batchMatchCount));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------
    private int countMatches() {
        return batchMatchCount;
    }

    private String typeText(InputType type) {
        return (type == null) ? "Unknown" : type.getLabel();
    }

    private String expectedText(CsvRow row) {
        return (row.getExpected() == null) ? "N/A" : row.getExpected().getLabel();
    }

    private String displayContent(String content) {
        return (content == null || content.isEmpty()) ? "(empty)" : content;
    }

    private String matchSymbol(RiskLevel expected, RiskLevel actual) {
        if (expected == null) {
            return "\u2014";
        }
        return (expected == actual) ? "\u2713" : "\u2717";
    }

    private void setStatus(String text) {
        statusLabel.setText(text);
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private void showInfo(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private static final class BatchEvent {
        private final int index;
        private final ScanResult result;
        private final int done;
        private final int total;

        private BatchEvent(int index, ScanResult result, int done, int total) {
            this.index = index;
            this.result = result;
            this.done = done;
            this.total = total;
        }

        /** A row started running (result is still null). */
        private static BatchEvent started(int index) {
            return new BatchEvent(index, null, 0, 0);
        }
    }
}
