package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.CatalogImportPreview;
import com.company.erp.purchaseerp.model.CatalogImportRow;
import com.company.erp.purchaseerp.model.CatalogImportStatus;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.CatalogItemRepository;
import com.company.erp.purchaseerp.repository.ProductTypeRepository;
import com.company.erp.purchaseerp.repository.ProductCategoryRepository;
import com.company.erp.purchaseerp.repository.MeasurementUnitRepository;
import com.company.erp.purchaseerp.model.ProductType;
import com.company.erp.purchaseerp.model.ProductCategory;
import com.company.erp.purchaseerp.model.MeasurementUnit;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class CatalogImportService {

    private static final String SHEET_NAME = "商品主檔";
    private static final List<String> REQUIRED_HEADERS = List.of(
            "品項類型", "品項名稱", "品項全名", "品項規格",
            "品項說明", "保存溫層", "大分類", "中分類",
            "小分類", "採購單位", "轉換單位", "初次報價"
    );

    private final CatalogItemRepository repository =
            new CatalogItemRepository();
    private final ProductTypeRepository productTypeRepository=new ProductTypeRepository();
    private final ProductCategoryRepository categoryRepository=new ProductCategoryRepository();
    private final MeasurementUnitRepository unitRepository=new MeasurementUnitRepository();

    public CatalogImportPreview preview(User user, File file)
            throws CatalogImportException, SQLException {
        requirePermission(user);
        validateFile(file);

        List<CatalogImportRow> parsedRows = resolveReferences(readWorkbook(file));
        Set<String> codes = new HashSet<>();
        parsedRows.stream()
                .filter(row -> row.getStatus() == CatalogImportStatus.READY)
                .map(CatalogImportRow::getItemCode)
                .forEach(codes::add);

        Set<String> existingCodes = repository.findExistingItemCodes(codes);
        List<CatalogImportRow> checkedRows = parsedRows.stream()
                .map(row -> existingCodes.contains(row.getItemCode())
                        && row.getStatus() == CatalogImportStatus.READY
                        ? row.withStatus(
                                CatalogImportStatus.DUPLICATE,
                                "品項代碼已存在，這筆不會重複匯入")
                        : row)
                .toList();

        return summarize(checkedRows);
    }

    private List<CatalogImportRow> resolveReferences(List<CatalogImportRow> rows) throws SQLException {
        Map<String,ProductType> types=productTypeRepository.findAll().stream().filter(ProductType::isActive)
                .collect(Collectors.toMap(ProductType::getName,Function.identity()));
        Map<String,ProductCategory> categories=categoryRepository.findAll().stream().filter(ProductCategory::isActive)
                .filter(v->v.getName()!=null&&!v.getName().startsWith("待補名稱"))
                .collect(Collectors.toMap(v->v.getLevel()+"|"+v.getCode(),Function.identity()));
        Map<String,MeasurementUnit> units=unitRepository.findAll().stream().filter(MeasurementUnit::isActive)
                .filter(v->v.getName()!=null&&!v.getName().startsWith("待補名稱"))
                .collect(Collectors.toMap(MeasurementUnit::getCode,Function.identity()));
        Set<String> paths=categoryRepository.findActivePathKeys();
        return rows.stream().map(row->{
            if(row.getStatus()==CatalogImportStatus.ERROR)return row;
            List<String> errors=new ArrayList<>(); ProductType type=types.get(row.getCategory());
            ProductCategory one=categories.get("1|"+row.getCategoryOneCode());
            boolean noMiddle=row.getCategoryOneCode()!=null
                    && row.getCategoryOneCode().equals(row.getCategoryTwoCode())
                    && Set.of("A001","A003","A008").contains(row.getCategoryOneCode());
            ProductCategory two=noMiddle?null:categories.get("2|"+row.getCategoryTwoCode());
            ProductCategory three=categories.get("3|"+row.getCategoryThreeCode());
            MeasurementUnit purchase=units.get(row.getUnit()),conversion=units.get(row.getConversionUnitCode());
            if(type==null)errors.add("品項類型無對照："+row.getCategory());
            if(one==null)errors.add("大分類無對照："+row.getCategoryOneCode());
            if(!noMiddle&&two==null)errors.add("中分類無對照："+row.getCategoryTwoCode());
            if(three==null)errors.add("小分類無對照："+row.getCategoryThreeCode());
            String pathKey=row.getCategoryOneCode()+"|"+(noMiddle?"<NONE>":row.getCategoryTwoCode())+"|"+row.getCategoryThreeCode();
            if(one!=null&&(noMiddle||two!=null)&&three!=null&&!paths.contains(pathKey))errors.add("三級分類組合不存在");
            if(purchase==null)errors.add("採購單位無對照："+row.getUnit());
            if(conversion==null)errors.add("轉換單位無對照："+row.getConversionUnitCode());
            CatalogImportStatus status=errors.isEmpty()?CatalogImportStatus.READY:CatalogImportStatus.ERROR;
            return row.withReferences(type==null?null:type.getId(),one==null?null:one.getId(),two==null?null:two.getId(),
                    three==null?null:three.getId(),purchase==null?null:purchase.getId(),conversion==null?null:conversion.getId(),
                    status,errors.isEmpty()?"資料與主檔對照通過":String.join("、",errors));
        }).toList();
    }

    public int importReadyRows(User user, CatalogImportPreview preview)
            throws CatalogImportException, SQLException {
        requirePermission(user);
        if (preview == null || preview.getReadyCount() == 0) {
            throw new CatalogImportException("目前沒有可匯入的資料");
        }

        List<CatalogImportRow> readyRows = preview.getRows().stream()
                .filter(row -> row.getStatus() == CatalogImportStatus.READY)
                .toList();
        return repository.insertImportedItems(readyRows);
    }

    private List<CatalogImportRow> readWorkbook(File file)
            throws CatalogImportException {
        DataFormatter formatter = new DataFormatter();
        List<CatalogImportRow> rows = new ArrayList<>();

        try (FileInputStream input = new FileInputStream(file);
             Workbook workbook = WorkbookFactory.create(input)) {
            Sheet sheet = workbook.getSheet(SHEET_NAME);
            if (sheet == null) {
                throw new CatalogImportException(
                        "找不到「" + SHEET_NAME + "」工作表");
            }

            validateHeaders(sheet.getRow(0), formatter);
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isCompletelyBlank(row, formatter)) continue;
                rows.add(parseRow(row, rowIndex + 1, formatter));
            }
        } catch (CatalogImportException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw new CatalogImportException(
                    "Excel 檔案無法讀取，請確認檔案沒有損壞或被鎖定",
                    exception
            );
        }

        if (rows.isEmpty()) {
            throw new CatalogImportException("Excel 中沒有可預覽的商品資料");
        }
        return rows;
    }

    private CatalogImportRow parseRow(
            Row row,
            int excelRowNumber,
            DataFormatter formatter
    ) {
        String type = value(row, 0, formatter);
        String name = value(row, 1, formatter);
        String fullName = value(row, 2, formatter);
        String specification = value(row, 3, formatter);
        String description = value(row, 4, formatter);
        String storage = value(row, 5, formatter);
        String typeOne = value(row, 6, formatter);
        String typeTwo = value(row, 7, formatter);
        String typeThree = value(row, 8, formatter);
        String purchaseUnit = value(row, 9, formatter);
        String conversionUnit = value(row, 10, formatter);
        String priceText = value(row, 11, formatter);
        String itemCode = "MES-" + String.format("%010d", excelRowNumber - 1);

        List<String> errors = new ArrayList<>();
        if (name.isBlank()) errors.add("品項名稱空白");
        if (purchaseUnit.isBlank()) errors.add("採購單位空白");

        BigDecimal price = BigDecimal.ZERO;
        try {
            if (priceText.isBlank()) {
                errors.add("初次報價空白");
            } else {
                price = new BigDecimal(priceText.replace(",", ""))
                        .setScale(2, RoundingMode.HALF_UP);
                if (price.signum() < 0) errors.add("初次報價不可小於 0");
            }
        } catch (NumberFormatException exception) {
            errors.add("初次報價不是有效數字");
        }

        String remark = buildRemark(
                fullName, description, storage,
                typeOne, typeTwo, typeThree, conversionUnit
        );
        CatalogImportStatus status = errors.isEmpty()
                ? CatalogImportStatus.READY
                : CatalogImportStatus.ERROR;

        return new CatalogImportRow(
                excelRowNumber, itemCode, name, type, specification,
                purchaseUnit, typeOne, typeTwo, typeThree, conversionUnit,
                price, remark, null, null, null, null, null, null, status,
                errors.isEmpty() ? "資料檢查通過" : String.join("、", errors)
        );
    }

    private String buildRemark(
            String fullName,
            String description,
            String storage,
            String typeOne,
            String typeTwo,
            String typeThree,
            String conversionUnit
    ) {
        List<String> parts = new ArrayList<>();
        addPart(parts, "品項全名", fullName);
        addPart(parts, "品項說明", description);
        addPart(parts, "保存溫層", storage);
        addPart(parts, "分類代碼", String.join(" / ", typeOne, typeTwo, typeThree));
        addPart(parts, "轉換單位", conversionUnit);
        return String.join("；", parts);
    }

    private void addPart(List<String> parts, String label, String value) {
        if (value != null && !value.isBlank()) parts.add(label + "：" + value);
    }

    private void validateHeaders(Row row, DataFormatter formatter)
            throws CatalogImportException {
        if (row == null) throw new CatalogImportException("Excel 第一列缺少欄位名稱");
        for (int index = 0; index < REQUIRED_HEADERS.size(); index++) {
            String actual = value(row, index, formatter);
            String expected = REQUIRED_HEADERS.get(index);
            if (!expected.equals(actual)) {
                throw new CatalogImportException(
                        "第 " + (index + 1) + " 欄應為「" + expected
                                + "」，實際是「" + actual + "」");
            }
        }
    }

    private boolean isCompletelyBlank(Row row, DataFormatter formatter) {
        for (int index = 0; index < REQUIRED_HEADERS.size(); index++) {
            if (!value(row, index, formatter).isBlank()) return false;
        }
        return true;
    }

    private String value(Row row, int column, DataFormatter formatter) {
        if (row == null || row.getCell(column) == null) return "";
        return formatter.formatCellValue(row.getCell(column)).trim();
    }

    private CatalogImportPreview summarize(List<CatalogImportRow> rows) {
        int ready = 0;
        int duplicate = 0;
        int error = 0;
        for (CatalogImportRow row : rows) {
            switch (row.getStatus()) {
                case READY -> ready++;
                case DUPLICATE -> duplicate++;
                case ERROR -> error++;
            }
        }
        return new CatalogImportPreview(rows, ready, duplicate, error);
    }

    private void validateFile(File file) throws CatalogImportException {
        if (file == null || !file.isFile()) {
            throw new CatalogImportException("請先選擇 Excel 檔案");
        }
        if (!file.getName().toLowerCase().endsWith(".xlsx")) {
            throw new CatalogImportException("目前只支援 .xlsx 檔案");
        }
    }

    private void requirePermission(User user) throws CatalogImportException {
        if (user == null || !(user.isAdmin() || user.hasRole("PURCHASER"))) {
            throw new CatalogImportException("只有管理者或採購人員可以匯入商品");
        }
    }
}
