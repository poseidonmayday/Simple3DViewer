package com.cgvsu;

import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.objreader.ObjReader;
import com.cgvsu.objreader.ObjReaderException;
import com.cgvsu.render_engine.Camera;
import com.cgvsu.render_engine.CameraManager;
import com.cgvsu.render_engine.MeshProcessor;
import com.cgvsu.render_engine.RenderEngine;
import com.cgvsu.render_engine.RenderSettings;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.AnchorPane;
import javafx.stage.FileChooser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

public class GuiController {
    @FXML private AnchorPane anchorPane;
    @FXML private Canvas canvas;
    @FXML private Label openHint;
    @FXML private CheckMenuItem drawMesh;
    @FXML private CheckMenuItem useTexture;
    @FXML private CheckMenuItem useLighting;
    @FXML private Menu cameraList;
    @FXML private MenuItem removeCameraItem;

    private final CameraManager cameras = new CameraManager(defaultCamera());
    private final RenderEngine renderer = new RenderEngine();
    private Model mesh;
    private BufferedImage texture;
    private boolean fitPending;
    private boolean redrawPending;

    @FXML
    private void initialize() {
        refreshCameraMenu();
        anchorPane.widthProperty().addListener(event -> requestRender());
        anchorPane.heightProperty().addListener(event -> requestRender());
    }

    // Render once after the current group of window or input events.
    @FXML
    private void requestRender() {
        if (!redrawPending) {
            redrawPending = true;
            Platform.runLater(this::render);
        }
    }

    private void render() {
        redrawPending = false;
        int width = (int) anchorPane.getWidth();
        int height = (int) (anchorPane.getHeight() - canvas.getLayoutY());
        if (mesh == null || width <= 0 || height <= 0) return;
        canvas.setWidth(width);
        canvas.setHeight(height);
        float aspect = (float) width / height;
        // The native file chooser can briefly leave the viewport with zero height.
        if (fitPending) {
            cameras.fit(mesh, aspect);
            fitPending = false;
        }
        Camera camera = cameras.active();
        camera.setAspectRatio(aspect);
        RenderSettings settings = new RenderSettings(drawMesh.isSelected(), useTexture.isSelected(),
                useLighting.isSelected(), 0xff8ad9e2);
        renderer.render(canvas.getGraphicsContext2D(), camera, List.of(mesh), width, height, settings, texture);
    }

    @FXML
    private void onOpenModelMenuItemClick() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Load Model");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Model (*.obj)", "*.obj", "*.OBJ"));
        File file = chooser.showOpenDialog(canvas.getScene().getWindow());
        if (file == null) return;
        try {
            Model source = ObjReader.read(Files.readString(file.toPath()));
            if (source.polygons.isEmpty()) throw new IllegalArgumentException("No faces found in this model.");
            updateGeometry(source);
            fitModel();
        } catch (IOException | ObjReaderException | IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        } catch (AssertionError e) {
            // With -ea, Polygon rejects short faces before the mesh validation runs.
            new Alert(Alert.AlertType.ERROR, "Each OBJ face needs at least three vertices.").showAndWait();
        }
    }

    // After an edit, rebuild the render mesh without resetting the camera.
    public void updateGeometry(Model source) {
        mesh = MeshProcessor.prepare(source);
        openHint.setVisible(mesh.polygons.isEmpty());
        requestRender();
    }

    @FXML
    private void loadTexture() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Load Texture");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images",
                "*.png", "*.jpg", "*.jpeg", "*.bmp", "*.PNG", "*.JPG", "*.JPEG", "*.BMP"));
        File file = chooser.showOpenDialog(canvas.getScene().getWindow());
        if (file == null) return;
        try {
            BufferedImage image = ImageIO.read(file);
            if (image == null) throw new IOException("Unsupported image");
            texture = image;
            useTexture.setSelected(true);
            requestRender();
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    private static Camera defaultCamera() {
        return new Camera(new Vector3f(0, 0, 100), new Vector3f(), 1, 1, 0.01f, 1000);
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
    @FXML private void handleCameraLeft()     { moveCamera(1, 0, 0); }
    @FXML private void handleCameraRight()    { moveCamera(-1, 0, 0); }
    @FXML private void handleCameraUp()       { moveCamera(0, 1, 0); }
    @FXML private void handleCameraDown()     { moveCamera(0, -1, 0); }
}
