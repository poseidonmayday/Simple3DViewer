package com.cgvsu;

import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.ModelExport;
import com.cgvsu.model.ModelTransform;
import com.cgvsu.objreader.ObjReader;
import com.cgvsu.objreader.ObjReaderException;
import com.cgvsu.objwriter.ObjWriter;
import com.cgvsu.render_engine.Camera;
import com.cgvsu.render_engine.CameraManager;
import com.cgvsu.render_engine.MeshProcessor;
import com.cgvsu.render_engine.RenderEngine;
import com.cgvsu.render_engine.RenderSettings;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

public class GuiController {

    @FXML private AnchorPane anchorPane;
    @FXML private Canvas canvas;
    @FXML private Label openHint;
    @FXML private CheckMenuItem drawMesh;
    @FXML private CheckMenuItem useTexture;
    @FXML private CheckMenuItem useLighting;
    @FXML private Menu cameraList;
    @FXML private MenuItem removeCameraItem;
    @FXML private ListView<SceneModel> modelList;
    @FXML private RadioMenuItem themeDark;
    @FXML private RadioMenuItem themeLight;

    private final CameraManager cameras =
            new CameraManager(defaultCamera());

    private final RenderEngine renderer = new RenderEngine();

    private Model sourceModel;
    private Model mesh;
    private final ObservableList<SceneModel> sceneModels =
            FXCollections.observableArrayList();

    private static class SceneModel {
        private final String name;
        private final Model source;
        private Model mesh;

        private SceneModel(String name, Model source) {
            this.name = name;
            this.source = source;
            this.mesh = MeshProcessor.prepare(source);
        }

        private void rebuildMesh() {
            this.mesh = MeshProcessor.prepare(source);
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private BufferedImage texture;
    private boolean fitPending;
    private boolean redrawPending;

    private double lastMouseX;
    private double lastMouseY;
    private static final float ORBIT_SENSITIVITY = 0.01f;
    private static final double ZOOM_SENSITIVITY = 0.0025;

    @FXML
    private void initialize() {
        refreshCameraMenu();
        modelList.setItems(sceneModels);

        modelList.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        sourceModel = newValue.source;
                        mesh = newValue.mesh;
                        fitModel();
                    } else {
                        sourceModel = null;
                        mesh = null;
                        requestRender();
                    }
                });

        initializeMouseControls();
        initializeCameraKeyboardControls();
        anchorPane.widthProperty().addListener(event -> requestRender());
        anchorPane.heightProperty().addListener(event -> requestRender());
    }

    @FXML
    private void setDarkTheme() {
        applyTheme("dark.css");
    }

    @FXML
    private void setLightTheme() {
        applyTheme("light.css");
    }

    private void applyTheme(String themeFile) {
        String resourcePath = "/com/cgvsu/fxml/css/" + themeFile;

        var resource = getClass().getResource(resourcePath);

        if (resource == null) {
            throw new IllegalStateException(
                    "Theme file not found: " + resourcePath
            );
        }

        anchorPane.getScene().getStylesheets().setAll(
                resource.toExternalForm()
        );
    }

    // Мышь управляет только активной камерой.
    private void initializeMouseControls() {
        canvas.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY) return;
            lastMouseX = event.getX();
            lastMouseY = event.getY();
        });

        canvas.setOnMouseDragged(event -> {
            if (mesh == null || !event.isPrimaryButtonDown()) return;
            double dx = event.getX() - lastMouseX;
            double dy = event.getY() - lastMouseY;
            lastMouseX = event.getX();
            lastMouseY = event.getY();

            cameras.orbit((float) (-dx * ORBIT_SENSITIVITY),
                    (float) (dy * ORBIT_SENSITIVITY));
            requestRender();
        });

        canvas.setOnScroll(event -> {
            if (mesh == null || event.getDeltaY() == 0) return;
            double exponent = -event.getDeltaY() * ZOOM_SENSITIVITY;
            // Ограничиваем изменение за одно событие колёсика.
            exponent = Math.max(-0.7, Math.min(0.7, exponent));
            cameras.zoom((float) Math.exp(exponent));
            requestRender();
            event.consume();
        });
    }



    @FXML
    private void requestRender() {
        if (!redrawPending) {
            redrawPending = true;
            Platform.runLater(this::render);
        }
    }

    private void render() {
        redrawPending = false;

        int width = (int) (anchorPane.getWidth() - 230);
        int height = (int) (anchorPane.getHeight() - canvas.getLayoutY());

        if (width <= 0 || height <= 0) return;

        canvas.setWidth(width);
        canvas.setHeight(height);

        canvas.getGraphicsContext2D().clearRect(
                0, 0, width, height
        );

        if (sceneModels.isEmpty()) {
            return;
        }
        float aspect = (float) width / height;

        if (fitPending) {
            cameras.fit(mesh, aspect);
            fitPending = false;
        }

        Camera camera = cameras.active();
        camera.setAspectRatio(aspect);

        RenderSettings settings = new RenderSettings(
                drawMesh.isSelected(),
                useTexture.isSelected(),
                useLighting.isSelected(),
                0xff8ad9e2
        );

        List<Model> meshes = sceneModels.stream()
                .map(model -> model.mesh)
                .toList();

        renderer.render(
                canvas.getGraphicsContext2D(),
                camera,
                meshes,
                width,
                height,
                settings,
                texture
        );
    }

    @FXML
    private void onOpenModelMenuItemClick() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Load Model");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Model (*.obj)", "*.obj", "*.OBJ"
                )
        );

        File file = chooser.showOpenDialog(
                canvas.getScene().getWindow()
        );

        if (file == null) return;

        try {
            Model source = ObjReader.read(
                    Files.readString(file.toPath())
            );

            if (source.polygons.isEmpty()) {
                throw new IllegalArgumentException(
                        "No faces found in this model."
                );
            }

            addModel(source, file.getName());

        } catch (IOException | IllegalArgumentException e) {

            new Alert(Alert.AlertType.ERROR,
                    e.getMessage()).showAndWait();

        } catch (AssertionError e) {
            new Alert(Alert.AlertType.ERROR,
                    "Each OBJ face needs at least three vertices."
            ).showAndWait();
        }
    }

    public void updateGeometry(Model source) {
        addModel(source, "Model " + (sceneModels.size() + 1));
    }

    private void addModel(Model source, String name) {
        SceneModel sceneModel = new SceneModel(name, source);

        sceneModels.add(sceneModel);
        modelList.getSelectionModel().select(sceneModel);

        openHint.setVisible(false);
        fitModel();
        requestRender();
    }

    @FXML
    private void removeSelectedModel() {
        SceneModel selected = modelList.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            return;
        }

        int index = sceneModels.indexOf(selected);

        sceneModels.remove(selected);

        if (sceneModels.isEmpty()) {
            modelList.getSelectionModel().clearSelection();
            sourceModel = null;
            mesh = null;
            openHint.setVisible(true);
            requestRender();
            return;
        }

        int nextIndex = Math.min(index, sceneModels.size() - 1);
        modelList.getSelectionModel().select(nextIndex);
        requestRender();
    }

    private SceneModel getSelectedSceneModel() {
        return modelList.getSelectionModel().getSelectedItem();
    }

    private Integer askElementIndex(String title, String message, int maxIndex) {
        TextInputDialog dialog = new TextInputDialog("1");

        dialog.setTitle(title);
        dialog.setHeaderText(message);
        dialog.setContentText("Element number:");

        dialog.initOwner(canvas.getScene().getWindow());

        var result = dialog.showAndWait();

        if (result.isEmpty()) {
            return null;
        }

        try {
            int number = Integer.parseInt(result.get().trim());

            if (number < 1 || number > maxIndex) {
                throw new NumberFormatException();
            }

            return number - 1;

        } catch (NumberFormatException e) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Enter a number from 1 to " + maxIndex + "."
            ).showAndWait();

            return null;
        }
    }

    @FXML
    private void removePolygon() {
        SceneModel selected = getSelectedSceneModel();

        if (selected == null) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Select a model first."
            ).showAndWait();
            return;
        }

        int polygonCount = selected.source.polygons.size();

        if (polygonCount == 0) {
            new Alert(
                    Alert.AlertType.INFORMATION,
                    "The model has no polygons."
            ).showAndWait();
            return;
        }

        Integer index = askElementIndex(
                "Remove Polygon",
                "The model contains " + polygonCount + " polygons.",
                polygonCount
        );

        if (index == null) {
            return;
        }

        selected.source.polygons.remove((int) index);

        rebuildSelectedModel(selected);
    }

    @FXML
    private void removeVertex() {
        SceneModel selected = getSelectedSceneModel();

        if (selected == null) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Select a model first."
            ).showAndWait();
            return;
        }

        int vertexCount = selected.source.vertices.size();

        if (vertexCount == 0) {
            new Alert(
                    Alert.AlertType.INFORMATION,
                    "The model has no vertices."
            ).showAndWait();
            return;
        }

        Integer index = askElementIndex(
                "Remove Vertex",
                "The model contains " + vertexCount + " vertices.",
                vertexCount
        );

        if (index == null) {
            return;
        }

        // Удаляем все полигоны, использующие эту вершину.
        selected.source.polygons.removeIf(
                polygon -> polygon.getVertexIndices().contains(index)
        );

        // Удаляем саму вершину.
        selected.source.vertices.remove((int) index);

        // Исправляем индексы оставшихся вершин.
        for (var polygon : selected.source.polygons) {
            var indices = polygon.getVertexIndices();

            for (int i = 0; i < indices.size(); i++) {
                int vertexIndex = indices.get(i);

                if (vertexIndex > index) {
                    indices.set(i, vertexIndex - 1);
                }
            }
        }

        rebuildSelectedModel(selected);
    }

    private void rebuildSelectedModel(SceneModel selected) {
        selected.rebuildMesh();

        sourceModel = selected.source;
        mesh = selected.mesh;

        openHint.setVisible(false);

        fitModel();
        requestRender();
    }

    @FXML
    private void saveOriginalModel() {
        saveModel(false);
    }

    @FXML
    private void saveTransformedModel() {
        saveModel(true);
    }

    // Сохраняем исходные полигоны, а не треугольники рендерера.
    private void saveModel(boolean applyTransform) {
        if (sourceModel == null) {
            new Alert(Alert.AlertType.WARNING,
                    "Load a model first.").showAndWait();
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle(applyTransform ? "Save Transformed Model" : "Save Original Model");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Model (*.obj)", "*.obj")
        );
        chooser.setInitialFileName(applyTransform ? "transformed.obj" : "original.obj");

        File file = chooser.showSaveDialog(canvas.getScene().getWindow());
        if (file == null) return;

        try {
            Model exportModel = ModelExport.forSaving(sourceModel, applyTransform);
            Files.writeString(file.toPath(), ObjWriter.write(exportModel));
        } catch (IOException | IllegalArgumentException | ArithmeticException e) {
            new Alert(Alert.AlertType.ERROR,
                    "Could not save model: " + e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void loadTexture() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Load Texture");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Images",
                        "*.png", "*.jpg", "*.jpeg", "*.bmp",
                        "*.PNG", "*.JPG", "*.JPEG", "*.BMP"
                )
        );

        File file = chooser.showOpenDialog(
                canvas.getScene().getWindow()
        );

        if (file == null) return;

        try {
            BufferedImage image = ImageIO.read(file);

            if (image == null) {
                throw new IOException("Unsupported image");
            }

            texture = image;
            useTexture.setSelected(true);
            requestRender();

        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR,
                    e.getMessage()).showAndWait();
        }
    }

    // Открытие окна преобразований модели
    @FXML
    private void showTransformDialog() {
        if (mesh == null) {
            new Alert(Alert.AlertType.WARNING,
                    "Load a model first.").showAndWait();
            return;
        }

        ModelTransform transform = mesh.getTransform();

        Vector3f scaling = transform.getScaling();
        Vector3f rotation = transform.getRotation();
        Vector3f translation = transform.getTranslation();

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Model Transform");
        dialog.initOwner(canvas.getScene().getWindow());

        ButtonType apply = new ButtonType(
                "Apply",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                apply, ButtonType.CANCEL
        );

        GridPane grid = new GridPane();

        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));

        grid.add(new Label("Parameter"), 0, 0);
        grid.add(new Label("X"), 1, 0);
        grid.add(new Label("Y"), 2, 0);
        grid.add(new Label("Z"), 3, 0);

        TextField[] scaleFields = addTransformRow(
                grid, 1, "Scale", scaling
        );

        TextField[] rotationFields = addTransformRow(
                grid, 2, "Rotation (deg)",
                new Vector3f(
                        (float) Math.toDegrees(rotation.x),
                        (float) Math.toDegrees(rotation.y),
                        (float) Math.toDegrees(rotation.z)
                )
        );

        TextField[] translationFields = addTransformRow(
                grid, 3, "Translation", translation
        );

        Label error = new Label();

        error.setStyle("-fx-text-fill: #c62828;");
        error.setWrapText(true);

        VBox content = new VBox(8, grid, error);

        dialog.getDialogPane().setContent(content);

        // Проверяем все параметры перед изменением модели
        dialog.getDialogPane().lookupButton(apply)
                .addEventFilter(ActionEvent.ACTION, event -> {

                    try {
                        Vector3f s = readVector(scaleFields);
                        Vector3f r = readVector(rotationFields);
                        Vector3f t = readVector(translationFields);

                        if (s.x == 0 || s.y == 0 || s.z == 0) {
                            throw new IllegalArgumentException(
                                    "Scale cannot be zero."
                            );
                        }

                        transform.setScaling(s.x, s.y, s.z);

                        transform.setRotation(
                                (float) Math.toRadians(r.x),
                                (float) Math.toRadians(r.y),
                                (float) Math.toRadians(r.z)
                        );

                        transform.setTranslation(t.x, t.y, t.z);

                    } catch (IllegalArgumentException e) {
                        error.setText(e.getMessage());
                        event.consume();
                    }
                });

        if (dialog.showAndWait().orElse(ButtonType.CANCEL)
                .equals(apply)) {

            requestRender();
        }
    }

    // Создание строки с тремя полями X, Y, Z
    private TextField[] addTransformRow(
            GridPane grid,
            int row,
            String name,
            Vector3f value
    ) {
        grid.add(new Label(name), 0, row);

        TextField[] fields = {
                new TextField(Float.toString(value.x)),
                new TextField(Float.toString(value.y)),
                new TextField(Float.toString(value.z))
        };

        for (int i = 0; i < fields.length; i++) {
            fields[i].setPrefColumnCount(7);
            grid.add(fields[i], i + 1, row);
        }

        return fields;
    }

    // Считывание и проверка координат
    private Vector3f readVector(TextField[] fields) {
        float[] values = new float[3];

        for (int i = 0; i < values.length; i++) {
            try {
                values[i] = Float.parseFloat(
                        fields[i].getText().trim().replace(',', '.')
                );
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        "Enter valid numbers in all fields."
                );
            }

            if (!Float.isFinite(values[i])) {
                throw new IllegalArgumentException(
                        "All values must be finite."
                );
            }
        }

        return new Vector3f(
                values[0], values[1], values[2]
        );
    }

    // Сброс преобразований модели
    @FXML
    private void resetTransform() {
        if (mesh == null) {
            new Alert(Alert.AlertType.WARNING,
                    "Load a model first.").showAndWait();
            return;
        }

        mesh.getTransform().reset();
        requestRender();
    }

    private static Camera defaultCamera() {
        return new Camera(
                new Vector3f(0, 0, 100),
                new Vector3f(),
                1, 1, 0.01f, 1000
        );
    }

    @FXML
    private void addCamera() {
        cameras.add(defaultCamera());
        fitModel();
        refreshCameraMenu();
    }

    @FXML
    private void removeCamera() {
        cameras.remove(cameras.activeIndex());
        refreshCameraMenu();
        requestRender();
    }

    @FXML
    private void fitModel() {
        fitPending = true;
        requestRender();
    }

    private void refreshCameraMenu() {
        cameraList.getItems().clear();
        ToggleGroup group = new ToggleGroup();
        for (int i = 0; i < cameras.size(); i++) {
            int index = i;
            RadioMenuItem item = new RadioMenuItem("Camera " + (i + 1));
            item.setToggleGroup(group);
            item.setSelected(i == cameras.activeIndex());
            item.setOnAction(event -> {
                cameras.select(index);
                requestRender();
            });
            cameraList.getItems().add(item);
        }
        removeCameraItem.setDisable(cameras.size() == 1);
    }

    private void moveCamera(float x, float y, float z) {
        cameras.move(x, y, z);
        requestRender();
    }

    @FXML private void handleCameraForward()  { moveCamera(0, 0, -1); }
    @FXML private void handleCameraBackward() { moveCamera(0, 0, 1); }
    @FXML private void handleCameraLeft()     { moveCamera(-1, 0, 0); }
    @FXML private void handleCameraRight()    { moveCamera(1, 0, 0); }
    @FXML private void handleCameraUp()       { moveCamera(0, 1, 0); }
    @FXML private void handleCameraDown()     { moveCamera(0, -1, 0); }

    private void initializeCameraKeyboardControls() {
        anchorPane.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene == null) {
                return;
            }

            newScene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                switch (event.getCode()) {
                    case UP -> handleCameraForward();
                    case DOWN -> handleCameraBackward();
                    case LEFT -> handleCameraLeft();
                    case RIGHT -> handleCameraRight();
                    default -> {
                        return;
                    }
                }

                event.consume();
            });
        });
    }
}
