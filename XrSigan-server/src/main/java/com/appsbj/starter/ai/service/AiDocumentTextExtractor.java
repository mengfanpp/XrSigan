package com.appsbj.starter.ai.service;

import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.ocr.TesseractOCRConfig;
import org.apache.tika.parser.pdf.PDFParserConfig;
import org.apache.tika.sax.BodyContentHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/**
 * 将知识库文件抽取为纯文本（md/txt 直读，其余走 Tika）。
 * <p>
 * 明确关闭 OCR：知识库只需 PDF/Office 内嵌文字，避免启动时调用 Tesseract 渲染整页。
 */
@Component
public class AiDocumentTextExtractor {

    private static final Logger log = LoggerFactory.getLogger(AiDocumentTextExtractor.class);
    private static final Set<String> PLAIN_TEXT = Set.of("md", "txt");
    private static final int MAX_CHARS = 500_000;
    /** BodyContentHandler 默认约 100k，这里放宽到与截断上限一致 */
    private static final int HANDLER_WRITE_LIMIT = MAX_CHARS + 1024;

    private final AutoDetectParser parser = new AutoDetectParser();
    private final ParseContext parseContext = buildParseContext();

    public String extract(Path path, String fileExt) throws IOException {
        String ext = fileExt != null
                ? fileExt.toLowerCase(Locale.ROOT)
                : AiKnowledgeTagUtils.normalizeExt(path.getFileName().toString());
        if (PLAIN_TEXT.contains(ext)) {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            return truncate(text);
        }
        try (InputStream in = Files.newInputStream(path)) {
            BodyContentHandler handler = new BodyContentHandler(HANDLER_WRITE_LIMIT);
            Metadata metadata = new Metadata();
            metadata.set("resourceName", path.getFileName().toString());
            parser.parse(in, handler, metadata, parseContext);
            return truncate(handler.toString());
        } catch (TikaException | SAXException e) {
            log.warn("Tika 解析失败 path={}：{}", path, e.getMessage());
            throw new IOException("无法解析文件：" + path.getFileName() + " — " + e.getMessage(), e);
        }
    }

    private static ParseContext buildParseContext() {
        TesseractOCRConfig ocrConfig = new TesseractOCRConfig();
        ocrConfig.setSkipOcr(true);

        PDFParserConfig pdfConfig = new PDFParserConfig();
        pdfConfig.setExtractInlineImages(false);
        pdfConfig.setExtractUniqueInlineImagesOnly(false);
        pdfConfig.setOcrStrategy(PDFParserConfig.OCR_STRATEGY.NO_OCR);

        ParseContext context = new ParseContext();
        context.set(TesseractOCRConfig.class, ocrConfig);
        context.set(PDFParserConfig.class, pdfConfig);
        return context;
    }

    private static String truncate(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text.replace("\u0000", " ").trim();
        if (normalized.length() <= MAX_CHARS) {
            return normalized;
        }
        return normalized.substring(0, MAX_CHARS) + "\n…(内容过长已截断)";
    }
}
