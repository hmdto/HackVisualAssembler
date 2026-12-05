import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;

public class Main {
    private final JFrame frame = new JFrame("Hack Visual Assembler");
    private final JTextArea editor = new JTextArea();
    private final DefaultTableModel codeModel = new DefaultTableModel(new String[]{"Line", "Assembly", "Type", "16-bit Machine Code", "Explanation"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel symbolModel = new DefaultTableModel(new String[]{"Symbol", "Address", "Kind"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable codeTable = new JTable(codeModel);
    private final JTable symbolTable = new JTable(symbolModel);
    private final JLabel status = new JLabel("Ready");
    private List<String> machineCode = new ArrayList<>();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().show());
    }

    private void show() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1180, 760);
        frame.setMinimumSize(new Dimension(900, 600));
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout(8, 8));

        JLabel heading = new JLabel("Hack Visual Assembler", SwingConstants.LEFT);
        heading.setFont(new Font("SansSerif", Font.BOLD, 23));
        heading.setBorder(new EmptyBorder(12, 14, 4, 14));
        frame.add(heading, BorderLayout.NORTH);

        editor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        editor.setText("// Adds 1 + 2 and stores the result in RAM[0]\n@1\nD=A\n@2\nD=D+A\n@0\nM=D\n(END)\n@END\n0;JMP\n");
        JScrollPane editorScroll = new JScrollPane(editor);
        editorScroll.setBorder(BorderFactory.createTitledBorder("Hack Assembly Code (.asm)"));

        styleTable(codeTable);
        styleTable(symbolTable);
        codeTable.getColumnModel().getColumn(0).setPreferredWidth(48);
        codeTable.getColumnModel().getColumn(1).setPreferredWidth(145);
        codeTable.getColumnModel().getColumn(2).setPreferredWidth(85);
        codeTable.getColumnModel().getColumn(3).setPreferredWidth(170);
        codeTable.getColumnModel().getColumn(4).setPreferredWidth(360);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Translation", new JScrollPane(codeTable));
        tabs.addTab("Symbol Table", new JScrollPane(symbolTable));
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, editorScroll, tabs);
        split.setResizeWeight(0.38);
        split.setBorder(new EmptyBorder(0, 10, 0, 10));
        frame.add(split, BorderLayout.CENTER);

        JButton assemble = new JButton("Assemble");
        JButton load = new JButton("Open .asm");
        JButton save = new JButton("Save .asm");
        JButton export = new JButton("Export .hack");
        JButton clear = new JButton("Clear Output");
        assemble.addActionListener(e -> assemble());
        load.addActionListener(e -> openAsm());
        save.addActionListener(e -> saveAsm());
        export.addActionListener(e -> exportHack());
        clear.addActionListener(e -> clearOutput());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        buttons.setBorder(new EmptyBorder(0, 10, 0, 10));
        buttons.add(assemble); buttons.add(load); buttons.add(save); buttons.add(export); buttons.add(clear);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        status.setBorder(new EmptyBorder(5, 14, 10, 14));
        bottom.add(status, BorderLayout.SOUTH);
        frame.add(bottom, BorderLayout.SOUTH);
        frame.setVisible(true);
    }

    private void styleTable(JTable table) {
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setRowHeight(25);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
    }

    private void assemble() {
        codeModel.setRowCount(0); symbolModel.setRowCount(0); machineCode.clear();
        try {
            Result result = new Assembler().assemble(editor.getText());
            for (Row row : result.rows) {
                codeModel.addRow(new Object[]{row.line, row.source, row.type, row.binary, row.explanation});
                machineCode.add(row.binary);
            }
            result.symbols.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e ->
                symbolModel.addRow(new Object[]{e.getKey(), e.getValue(), predefined(e.getKey()) ? "Predefined" : "Label / Variable"}));
            status.setForeground(new Color(20, 120, 65));
            status.setText("Success: " + machineCode.size() + " machine instructions generated.");
        } catch (AssemblyException ex) {
            status.setForeground(new Color(180, 35, 35));
            status.setText("Assembly error: " + ex.getMessage());
            JOptionPane.showMessageDialog(frame, ex.getMessage(), "Assembly Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean predefined(String s) {
        return Set.of("SP", "LCL", "ARG", "THIS", "THAT", "SCREEN", "KBD").contains(s) || s.matches("R(?:[0-9]|1[0-5])");
    }

    private void clearOutput() {
        codeModel.setRowCount(0); symbolModel.setRowCount(0); machineCode.clear(); status.setText("Output cleared.");
    }

    private void openAsm() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            try { editor.setText(Files.readString(chooser.getSelectedFile().toPath())); status.setText("Opened: " + chooser.getSelectedFile().getName()); }
            catch (IOException ex) { showError(ex); }
        }
    }

    private void saveAsm() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("Program.asm"));
        if (chooser.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION) {
            try { Files.writeString(chooser.getSelectedFile().toPath(), editor.getText()); status.setText("Assembly source saved."); }
            catch (IOException ex) { showError(ex); }
        }
    }

    private void exportHack() {
        if (machineCode.isEmpty()) { JOptionPane.showMessageDialog(frame, "Assemble a program first."); return; }
        JFileChooser chooser = new JFileChooser(); chooser.setSelectedFile(new File("Program.hack"));
        if (chooser.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION) {
            try { Files.write(chooser.getSelectedFile().toPath(), machineCode, StandardCharsets.UTF_8); status.setText("Exported " + machineCode.size() + " instructions to .hack file."); }
            catch (IOException ex) { showError(ex); }
        }
    }

    private void showError(Exception ex) { JOptionPane.showMessageDialog(frame, ex.getMessage(), "File Error", JOptionPane.ERROR_MESSAGE); }

    static class Row {
        int line; String source, type, binary, explanation;
        Row(int l, String s, String t, String b, String x) { line=l; source=s; type=t; binary=b; explanation=x; }
    }
    static class Result { List<Row> rows = new ArrayList<>(); Map<String,Integer> symbols = new HashMap<>(); }
    static class AssemblyException extends Exception { AssemblyException(String m) { super(m); } }

    static class Assembler {
        private static final Map<String,String> COMP = new HashMap<>();
        private static final Map<String,String> DEST = new HashMap<>();
        private static final Map<String,String> JUMP = new HashMap<>();
        static {
            String[][] comps = {
                {"0","0101010"},{"1","0111111"},{"-1","0111010"},{"D","0001100"},{"A","0110000"},{"!D","0001101"},{"!A","0110001"},{"-D","0001111"},{"-A","0110011"},{"D+1","0011111"},{"A+1","0110111"},{"D-1","0001110"},{"A-1","0110010"},{"D+A","0000010"},{"D-A","0010011"},{"A-D","0000111"},{"D&A","0000000"},{"D|A","0010101"},
                {"M","1110000"},{"!M","1110001"},{"-M","1110011"},{"M+1","1110111"},{"M-1","1110010"},{"D+M","1000010"},{"D-M","1010011"},{"M-D","1000111"},{"D&M","1000000"},{"D|M","1010101"}
            };
            for (String[] p : comps) COMP.put(p[0],p[1]);
            DEST.put("","000"); DEST.put("M","001"); DEST.put("D","010"); DEST.put("MD","011"); DEST.put("A","100"); DEST.put("AM","101"); DEST.put("AD","110"); DEST.put("AMD","111");
            JUMP.put("","000"); JUMP.put("JGT","001"); JUMP.put("JEQ","010"); JUMP.put("JGE","011"); JUMP.put("JLT","100"); JUMP.put("JNE","101"); JUMP.put("JLE","110"); JUMP.put("JMP","111");
        }

        Result assemble(String source) throws AssemblyException {
            Result result = new Result();
            result.symbols.put("SP",0); result.symbols.put("LCL",1); result.symbols.put("ARG",2); result.symbols.put("THIS",3); result.symbols.put("THAT",4);
            for (int i=0;i<16;i++) result.symbols.put("R"+i,i);
            result.symbols.put("SCREEN",16384); result.symbols.put("KBD",24576);
            String[] lines = source.split("\\R", -1);
            List<SourceLine> instructions = new ArrayList<>();
            int rom = 0;
            for (int i=0;i<lines.length;i++) {
                String clean = clean(lines[i]); if (clean.isEmpty()) continue;
                if (clean.startsWith("(")) {
                    if (!clean.matches("\\([A-Za-z_.$:][A-Za-z0-9_.$:]*\\)")) throw error(i+1,"Invalid label declaration: " + clean);
                    String label = clean.substring(1,clean.length()-1);
                    if (result.symbols.containsKey(label)) throw error(i+1,"Duplicate or reserved symbol: " + label);
                    result.symbols.put(label,rom);
                } else { instructions.add(new SourceLine(i+1,clean)); rom++; }
            }
            int nextVariable = 16;
            for (SourceLine line : instructions) {
                String code = line.code;
                if (code.startsWith("@")) {
                    String value = code.substring(1).trim();
                    if (value.isEmpty()) throw error(line.number,"Missing value after @");
                    if (value.matches("[0-9]+")) {
                        long n; try { n=Long.parseLong(value); } catch(NumberFormatException e) { throw error(line.number,"Invalid A-instruction value"); }
                        if (n>32767) throw error(line.number,"A-instruction address must be between 0 and 32767");
                    } else {
                        if (!value.matches("[A-Za-z_.$:][A-Za-z0-9_.$:]*")) throw error(line.number,"Invalid symbol: " + value);
                        if (!result.symbols.containsKey(value)) result.symbols.put(value,nextVariable++);
                    }
                }
            }
            for (SourceLine line : instructions) {
                String code=line.code; String binary, type, explanation;
                if (code.startsWith("@")) {
                    String value=code.substring(1).trim(); int address;
                    try { address=Integer.parseInt(value); } catch(NumberFormatException e) { address=result.symbols.get(value); }
                    binary=String.format("0%15s",Integer.toBinaryString(address)).replace(' ','0');
                    type="A-instruction"; explanation="A-instruction: 0 + 15-bit address/value ("+address+").";
                } else {
                    String dest="", comp=code, jump="";
                    if (code.contains("=")) { String[] p=code.split("=",-1); if(p.length!=2) throw error(line.number,"Invalid destination syntax"); dest=p[0].trim(); comp=p[1].trim(); }
                    if (comp.contains(";")) { String[] p=comp.split(";",-1); if(p.length!=2) throw error(line.number,"Invalid jump syntax"); comp=p[0].trim(); jump=p[1].trim(); }
                    if (!DEST.containsKey(dest)) throw error(line.number,"Invalid dest field: " + dest);
                    if (!COMP.containsKey(comp)) throw error(line.number,"Invalid comp field: " + comp);
                    if (!JUMP.containsKey(jump)) throw error(line.number,"Invalid jump field: " + jump);
                    binary="111"+COMP.get(comp)+DEST.get(dest)+JUMP.get(jump);
                    type="C-instruction"; explanation="C-instruction: 111 | comp="+COMP.get(comp)+" | dest="+DEST.get(dest)+" | jump="+JUMP.get(jump)+".";
                }
                result.rows.add(new Row(line.number,code,type,binary,explanation));
            }
            return result;
        }
        private static String clean(String s) { int c=s.indexOf("//"); if(c>=0)s=s.substring(0,c); return s.replaceAll("\\s+","").trim(); }
        private static AssemblyException error(int line,String message) { return new AssemblyException("Line "+line+": "+message); }
        static class SourceLine { int number; String code; SourceLine(int n,String c){number=n;code=c;} }
    }
}
