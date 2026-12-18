package com.sahoorajesh.businesstycoon;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.Preferences;
import java.text.NumberFormat;
import java.util.Locale;

public class TycoonGame extends ApplicationAdapter {
    private PerspectiveCamera camera;
    private ModelBatch modelBatch;
    private Environment environment;
    private ModelBuilder modelBuilder;
    private final Array<Model> models = new Array<>();
    private final Array<ModelInstance> scene = new Array<>();
    private SpriteBatch uiBatch;
    private BitmapFont font;
    private ShapeRenderer shapes;
    private Preferences save;

    private double cash;
    private double incomePerSecond;
    private int employees;
    private int desks;
    private int contractsCompleted;
    private float activeContractProgress;
    private int level;
    private float simTime;
    private float cameraAngle = 48f;
    private float cameraDistance = 9.2f;
    private String notice = "Welcome! Complete contracts to grow your company.";
    private float noticeTimer = 5f;

    private final NumberFormat money = NumberFormat.getCurrencyInstance(Locale.US);

    @Override
    public void create() {
        modelBatch = new ModelBatch();
        uiBatch = new SpriteBatch();
        font = new BitmapFont();
        font.getData().setScale(1.05f);
        shapes = new ShapeRenderer();
        modelBuilder = new ModelBuilder();
        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.72f, 0.74f, 0.82f, 1f));
        environment.add(new DirectionalLight().set(0.95f, 0.92f, 0.82f, -1f, -0.8f, -0.4f));

        camera = new PerspectiveCamera(48, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.position.set(6.2f, 6.0f, 7.4f);
        camera.lookAt(0f, 0f, 0f);
        camera.near = 0.1f;
        camera.far = 100f;
        camera.update();

        save = Gdx.app.getPreferences("business-tycoon-save");
        cash = save.getFloat("cash", 10000f);
        employees = save.getInteger("employees", 2);
        desks = save.getInteger("desks", 2);
        contractsCompleted = save.getInteger("contracts", 0);
        level = save.getInteger("level", 1);
        incomePerSecond = employees * 1.4;
        activeContractProgress = save.getFloat("progress", 0f);

        buildOffice();
        Gdx.input.setInputProcessor(new InputAdapter() {
            private float downX, downY;
            @Override public boolean touchDown(int x, int y, int pointer, int button) {
                downX = x; downY = y; return true;
            }
            @Override public boolean touchUp(int x, int y, int pointer, int button) {
                float sx = x;
                float sy = Gdx.graphics.getHeight() - y;
                if (sy < Math.max(118f, Gdx.graphics.getHeight() * 0.19f)) {
                    if (sx < Gdx.graphics.getWidth() * 0.34f) hireEmployee();
                    else if (sx < Gdx.graphics.getWidth() * 0.67f) takeContract();
                    else upgradeOffice();
                } else if (Math.abs(x - downX) + Math.abs(y - downY) > 30) {
                    cameraAngle += (x - downX) * 0.35f;
                    cameraDistance = Math.max(8f, Math.min(19f, cameraDistance + (y - downY) * 0.025f));
                    updateCamera();
                }
                return true;
            }
            @Override public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.BACK) return true;
                return false;
            }
        });
    }

    private void addModel(Model model, float x, float y, float z, float scaleX, float scaleY, float scaleZ) {
        models.add(model);
        ModelInstance instance = new ModelInstance(model);
        instance.transform.setToTranslation(x, y, z).scale(scaleX, scaleY, scaleZ);
        scene.add(instance);
    }

    private Model box(float w, float h, float d, Color color) {
        return modelBuilder.createBox(w, h, d,
            new Material(ColorAttribute.createDiffuse(color)),
            VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
    }

    private void buildOffice() {
        // A warmer, furnished office shell instead of an isolated white platform.
        Color floor = new Color(0.48f, 0.53f, 0.57f, 1f);
        Color wall = new Color(0.16f, 0.22f, 0.29f, 1f);
        Color trim = new Color(0.08f, 0.13f, 0.19f, 1f);
        addModel(box(10f, 0.18f, 8f, floor), 0, -0.12f, 0, 1, 1, 1);
        // Raised skirting and three enclosing walls create a readable room.
        addModel(box(10.2f, 0.16f, 0.18f, trim), 0, 0.12f, -4f, 1, 1, 1);
        addModel(box(10.2f, 0.16f, 0.18f, trim), 0, 0.12f, 4f, 1, 1, 1);
        addModel(box(0.18f, 0.16f, 8f, trim), -5f, 0.12f, 0, 1, 1, 1);
        addModel(box(0.18f, 0.16f, 8f, trim), 5f, 0.12f, 0, 1, 1, 1);
        addModel(box(10f, 2.6f, 0.18f, wall), 0, 1.35f, -4f, 1, 1, 1);
        addModel(box(0.18f, 2.6f, 8f, wall), -5f, 1.35f, 0, 1, 1, 1);
        // Bright windows, wall panels and a company feature wall.
        addModel(box(3.2f, 1.15f, 0.06f, new Color(0.20f,0.55f,0.68f,1f)), -1.9f, 1.75f, -3.88f, 1, 1, 1);
        addModel(box(3.2f, 1.15f, 0.06f, new Color(0.20f,0.55f,0.68f,1f)), 2.0f, 1.75f, -3.88f, 1, 1, 1);
        addModel(box(2.4f, 0.55f, 0.08f, new Color(0.10f,0.34f,0.42f,1f)), 0, 0.75f, -3.86f, 1, 1, 1);
        // Subtle floor zones make the work area feel intentional.
        addModel(box(8.8f, 0.025f, 2.5f, new Color(0.57f,0.60f,0.61f,1f)), 0, 0.0f, -1.5f, 1, 1, 1);
        for (int i = 0; i < desks; i++) addDesk(i);
        // Small indoor plants at the room corners.
        addModel(modelBuilder.createCylinder(0.42f,0.48f,0.42f,12,
            new Material(ColorAttribute.createDiffuse(new Color(0.34f,0.20f,0.13f,1f))),
            VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal), -4.1f,0.24f,-3.2f,1,1,1);
        addModel(modelBuilder.createSphere(0.85f,1.0f,0.85f,12,12,
            new Material(ColorAttribute.createDiffuse(new Color(0.18f,0.48f,0.30f,1f))),
            VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal), -4.1f,0.92f,-3.2f,1,1,1);
    }

    private void addDesk(int index) {
        float x = -2.8f + (index % 3) * 2.8f;
        float z = -1.8f + (index / 3) * 2.8f;
        addModel(box(1.45f, 0.13f, 0.85f, new Color(0.48f, 0.29f, 0.17f, 1f)), x, 0.85f, z, 1, 1, 1);
        addModel(box(0.11f, 0.8f, 0.11f, new Color(0.25f, 0.27f, 0.3f, 1f)), x - 0.55f, 0.4f, z - 0.27f, 1, 1, 1);
        addModel(box(0.11f, 0.8f, 0.11f, new Color(0.25f, 0.27f, 0.3f, 1f)), x + 0.55f, 0.4f, z - 0.27f, 1, 1, 1);
        addModel(box(0.72f, 0.48f, 0.07f, new Color(0.12f, 0.16f, 0.2f, 1f)), x, 1.18f, z - 0.2f, 1, 1, 1);
        addModel(box(0.65f, 0.4f, 0.025f, new Color(0.2f, 0.65f, 0.78f, 1f)), x, 1.19f, z - 0.15f, 1, 1, 1);
        if (index < employees) {
            addModel(modelBuilder.createCylinder(0.36f, 1.15f, 0.36f, 12,
                new Material(ColorAttribute.createDiffuse(index % 2 == 0 ? new Color(0.25f,0.48f,0.82f,1f) : new Color(0.85f,0.48f,0.24f,1f))),
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal), x, 0.62f, z + 0.75f, 1, 1, 1);
            addModel(modelBuilder.createSphere(0.42f,0.42f,0.42f,12,12,
                new Material(ColorAttribute.createDiffuse(new Color(0.88f,0.68f,0.5f,1f))),
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal), x, 1.35f, z + 0.75f, 1, 1, 1);
        }
    }

    private void rebuildOffice() {
        for (Model m : models) m.dispose();
        models.clear(); scene.clear();
        buildOffice();
    }

    private void hireEmployee() {
        double cost = 1200 + employees * 500;
        if (cash < cost) { toast("Not enough cash to hire."); return; }
        if (employees >= desks) { toast("Upgrade the office to add another workstation."); return; }
        cash -= cost; employees++; incomePerSecond += 1.4;
        rebuildOffice(); persist(); toast("New employee hired!");
    }

    private void takeContract() {
        if (activeContractProgress > 0) { toast("Finish your current contract first."); return; }
        activeContractProgress = 1;
        toast("Contract started. Your team is working!");
        persist();
    }

    private void upgradeOffice() {
        double cost = 2500 + desks * 900;
        if (cash < cost) { toast("Not enough cash for an office upgrade."); return; }
        cash -= cost; desks++;
        rebuildOffice(); persist(); toast("Workstation added. Hire another employee!");
    }

    private void toast(String message) { notice = message; noticeTimer = 3.5f; }

    private void persist() {
        save.putFloat("cash", (float) cash);
        save.putInteger("employees", employees);
        save.putInteger("desks", desks);
        save.putInteger("contracts", contractsCompleted);
        save.putInteger("level", level);
        save.putFloat("progress", activeContractProgress);
        save.flush();
    }

    private void updateCamera() {
        double radians = Math.toRadians(cameraAngle);
        camera.position.set((float)Math.cos(radians) * cameraDistance, cameraDistance * 0.72f,
            (float)Math.sin(radians) * cameraDistance);
        camera.lookAt(0, 0.3f, 0); camera.update();
    }

    @Override public void render() {
        float delta = Math.min(Gdx.graphics.getDeltaTime(), 0.1f);
        simTime += delta;
        cash += incomePerSecond * delta;
        if (activeContractProgress > 0) {
            activeContractProgress += delta * 10f;
            if (activeContractProgress >= 100) {
                activeContractProgress = 0; contractsCompleted++;
                double reward = 1800 + employees * 350;
                cash += reward; level = 1 + contractsCompleted / 3;
                toast("Contract completed! +" + money.format(reward));
                persist();
            }
        }
        if (noticeTimer > 0) noticeTimer -= delta;
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        Gdx.gl.glClearColor(0.055f, 0.075f, 0.10f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        camera.update();
        modelBatch.begin(camera);
        for (ModelInstance instance : scene) modelBatch.render(instance, environment);
        modelBatch.end();
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        drawHud();
    }

    private void drawHud() {
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        float scale = Math.max(0.9f, Math.min(1.4f, h / 700f));
        float topH = 82f * scale;
        float bottomH = 132f * scale;
        float margin = 12f * scale;
        float gap = 9f * scale;
        float cardW = (w - margin * 2f - gap * 2f) / 3f;

        // Dark, high-contrast status header.
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.035f, 0.055f, 0.085f, 0.97f);
        shapes.rect(0, h - topH, w, topH);
        shapes.setColor(0.08f, 0.13f, 0.19f, 0.98f);
        shapes.rect(0, 0, w, bottomH);

        // Three clearly separated action cards.
        float buttonY = margin;
        float buttonH = bottomH - margin * 2f;
        Color[] buttonColors = {
            new Color(0.10f, 0.39f, 0.30f, 1f),
            new Color(0.12f, 0.32f, 0.52f, 1f),
            new Color(0.43f, 0.27f, 0.12f, 1f)
        };
        for (int i = 0; i < 3; i++) {
            float x = margin + i * (cardW + gap);
            shapes.setColor(buttonColors[i]);
            shapes.rect(x, buttonY, cardW, buttonH);
            shapes.setColor(1f, 1f, 1f, 0.12f);
            shapes.rect(x, buttonY + buttonH - 3f * scale, cardW, 3f * scale);
        }

        // Contract progress track.
        if (activeContractProgress > 0) {
            float trackW = Math.min(w * 0.34f, 260f * scale);
            float trackX = w - trackW - margin;
            float trackY = h - topH - 22f * scale;
            shapes.setColor(0.16f, 0.20f, 0.25f, 1f);
            shapes.rect(trackX, trackY, trackW, 7f * scale);
            shapes.setColor(0.98f, 0.68f, 0.22f, 1f);
            shapes.rect(trackX, trackY, trackW * Math.min(1f, activeContractProgress / 100f), 7f * scale);
        }
        shapes.end();

        uiBatch.begin();
        // Readable type sizes scale with the available screen height.
        font.getData().setScale(1.35f * scale);
        font.setColor(Color.WHITE);
        font.draw(uiBatch, "MY COMPANY", margin + 3f * scale, h - 20f * scale);

        font.getData().setScale(1.85f * scale);
        font.setColor(new Color(0.42f, 0.92f, 0.70f, 1f));
        font.draw(uiBatch, money.format(cash), margin + 3f * scale, h - 51f * scale);

        float statsX = w * 0.48f;
        font.getData().setScale(1.25f * scale);
        font.setColor(Color.WHITE);
        font.draw(uiBatch, "LEVEL  " + level, statsX, h - 25f * scale);
        font.draw(uiBatch, "TEAM  " + employees + "/" + desks, statsX + 112f * scale, h - 25f * scale);
        font.draw(uiBatch, "CONTRACTS  " + contractsCompleted, statsX + 245f * scale, h - 25f * scale);
        font.setColor(new Color(0.68f, 0.77f, 0.85f, 1f));
        font.draw(uiBatch, "INCOME  " + money.format(incomePerSecond) + " / sec", statsX, h - 54f * scale);

        if (activeContractProgress > 0) {
            font.setColor(new Color(1f, 0.78f, 0.35f, 1f));
            font.draw(uiBatch, "PROJECT  " + Math.min(100, (int)activeContractProgress) + "%", w - 155f * scale, h - topH - 7f * scale);
        }

        // Action names and plain-language explanations make the next step obvious.
        font.getData().setScale(1.45f * scale);
        font.setColor(Color.WHITE);
        font.draw(uiBatch, "HIRE TEAMMATE", margin + 12f * scale, buttonY + buttonH - 28f * scale);
        font.draw(uiBatch, "TAKE A CLIENT PROJECT", margin + cardW + gap + 12f * scale, buttonY + buttonH - 28f * scale);
        font.draw(uiBatch, "UPGRADE WORKSPACE", margin + 2f * (cardW + gap) + 12f * scale, buttonY + buttonH - 28f * scale);

        font.getData().setScale(1.05f * scale);
        font.setColor(new Color(0.94f, 0.96f, 0.98f, 1f));
        double hireCost = 1200 + employees * 500;
        double officeCost = 2500 + desks * 900;
        font.draw(uiBatch, employees >= desks ? "Need another desk" : "Cost  " + money.format(hireCost), margin + 12f * scale, buttonY + 22f * scale);
        font.draw(uiBatch, activeContractProgress > 0 ? "Project running  •  " + Math.min(100,(int)activeContractProgress) + "%" : "Reward  " + money.format(1800 + employees * 350), margin + cardW + gap + 12f * scale, buttonY + 22f * scale);
        font.draw(uiBatch, "Cost  " + money.format(officeCost), margin + 2f * (cardW + gap) + 12f * scale, buttonY + 22f * scale);

        if (noticeTimer > 0) {
            float noticeY = h - topH - 14f * scale;
            font.getData().setScale(1.15f * scale);
            font.setColor(new Color(1f, 0.88f, 0.58f, 1f));
            font.draw(uiBatch, notice, margin + 3f * scale, noticeY);
        }

        font.getData().setScale(1f);
        uiBatch.end();
    }

    @Override public void resize(int width, int height) {
        camera.viewportWidth = width; camera.viewportHeight = height; camera.update();
    }

    @Override public void pause() { persist(); }
    @Override public void resume() {}
    @Override public void dispose() {
        persist();
        for (Model model : models) model.dispose();
        modelBatch.dispose(); uiBatch.dispose(); font.dispose(); shapes.dispose();
    }
}
