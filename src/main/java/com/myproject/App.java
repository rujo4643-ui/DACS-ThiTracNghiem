package com.myproject;

import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Random;
import java.util.Set;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

public class App extends Application {
    public static App main;
    public static Scene scene;
    public static Stage stage;
    public static String username;

    // UTILITIES
    public static void setSection(String section) {
        Node sectionPane = scene.lookup("#" + section);
        if (sectionPane == null) sectionPane = scene.lookup("#notfound");
        sectionPane.setVisible(true);

        for (Node node : (scene.getRoot().lookupAll(".section"))) {
            if (node == sectionPane || node.isVisible() == false) continue;
            FadeTransition fadeOut1 = new FadeTransition(Duration.seconds(0.2), node);
            fadeOut1.setOnFinished(e -> node.setVisible(false));
            fadeOut1.setToValue(0.0);
            fadeOut1.play();
        }

        PauseTransition pause = new PauseTransition(Duration.seconds(0.5));
        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.2), sectionPane);
        SequentialTransition sequential = new SequentialTransition(sectionPane, pause, fadeIn);
        fadeIn.setToValue(1.0);
        sequential.play();
    }
    public void setScene(String sceneName, String user) {
        if (!sceneName.equals("main"))return;
        username = user;
        setScene("main");
        main();
    }
    public void setScene(String sceneName) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("fxml/" + sceneName + ".fxml"));
            if (scene == null) {
                scene = new Scene(root);
                stage.setScene(scene);
                scene.getStylesheets().add(getClass().getResource("app.css").toExternalForm());
            } else
                scene.setRoot(root);
        } catch (IOException e) {
            System.err.println(e);
        }

        switch (sceneName) {
            case "register":
                FormFunction.register();
                break;
            case "login":
                FormFunction.login();
                break;
        }
    }
    static String encode(String str) {
        String encoded = "";
        for (char character : str.toCharArray()) {
            encoded += (char) (character + 1);
        }

        return encoded;
    }
    public static Node getElement(String name) {
        try {
            return FXMLLoader.load(App.class.getResource("fxml/" + name + ".fxml"));
        } catch (IOException e) {
            return null;
        }
    }
    public static String getAvatar(String username) {
        try {
            ResultSet avatar = Sql.executeQuery("SELECT AVATAR FROM ACCOUNT WHERE USERNAME LIKE '" + username + "'");
            if (avatar.next() && !avatar.getString("AVATAR").isBlank())
                return avatar.getString("AVATAR");
        } catch (SQLException e) {}
        return "https://atlasfamilyhealthcenter.com/wp-content/uploads/2017/12/blank-avatar.png";
    }
    public static Image getTestImg(String url) {
        return new Image(url.isBlank() ? "file:C:/Users/ACER/Downloads/Java/thitracnghiem/src/main/resources/com/myproject/image/background.jpg" : url, true);
    }
    public static String getFormattedId(int id) {
        return String.format("  #%04d  ", id);
    }
    public static String getTotalQuest(String id) {
        try {
            ResultSet rs = Sql.executeQuery("SELECT COUNT(*) AS TOTAL FROM QUEST GROUP BY TEST HAVING TEST = " + id);
            if (rs.next()) 
                return Integer.toString(rs.getInt("TOTAL"));
        } catch (SQLException er) {
        }

        return "0";
    }
    
    // LIST FUNCTIONS
    public static String[] getTestDetail(ResultSet rs) {
        try {
            return new String[] {
                getFormattedId(rs.getInt("ID")), 
                rs.getString("TITLE"), 
                rs.getString("CREATOR"), 
                rs.getString("DESCRIPTION"),
                rs.getString("IMG"),
                rs.getTime("DT") + " " + rs.getDate("DT")
            };
        } catch (SQLException e) {
            return null;
        }
    }
    public static Node createPreview(String[] testDetail) {
        Node testChild = getElement("preview");
        ((Text) testChild.lookup(".id")).setText(testDetail[0]);
        ((Label) testChild.lookup(".title")).setText(testDetail[1]);
        ((Text) testChild.lookup(".creator")).setText(testDetail[2]);
        ((ImageView) testChild.lookup(".image")).setImage(getTestImg(testDetail[4]));

        testChild.setOnMouseClicked(e -> {
            setSection("detail");
            ((Text) scene.lookup("#detail #id")).setText(testDetail[0]);
            ((Text) scene.lookup("#detail #title")).setText(testDetail[1]);
            ((Text) scene.lookup("#detail #creator")).setText(testDetail[2]);
            ((Label) scene.lookup("#detail #description")).setText(testDetail[3]);
            ((Text) scene.lookup("#detail #date")).setText(testDetail[5].replaceAll("-", "/"));
            
            int total = 0;
            try {
                ResultSet rs = Sql.executeQuery("SELECT COUNT(*) AS TOTAL FROM QUEST GROUP BY TEST HAVING TEST = " + Integer.valueOf(testDetail[0].trim().substring(2)));
                if (rs.next()) 
                    total = rs.getInt("TOTAL");
            } catch (SQLException er) {
            }
            ((Text) scene.lookup("#detail #total")).setText(Integer.toString(total));

            ((ImageView) scene.lookup("#detail #image"))
                    .setImage(((ImageView) testChild.lookup(".image")).getImage());
            ((Pane) scene.lookup("#detail #avatar"))
                .setStyle("-fx-background-image: url(\"" + getAvatar(testDetail[2]) + "\");");
        });

        return testChild;
    }
    public static void createList(String url, String heading) {
        Pane group = (Pane) ((ScrollPane) scene.lookup("#group #scrollPane")).getContent();
        group.getChildren().clear();

        try {
            ResultSet rs = Sql.executeQuery("SELECT * FROM TEST " + url);
            while (rs.next())
                group.getChildren().add(createPreview(getTestDetail(rs)));
        } catch (SQLException er) {
        }

        if (group.getChildren().isEmpty())
            setSection("notfound");
        else {
            ((Text) scene.lookup("#group .heading")).setText(heading.toUpperCase());
            setSection("group");
        }
    }
    
    // CREATE FUNCTIONS
    public static int edit = -1;
    public static ArrayList<ArrayList<String>> quests = new ArrayList<>();

    public static void update() {
        VBox create = (VBox) ((ScrollPane) scene.lookup("#create #scrollPane")).getContent();
        create.getChildren().clear();

        for (int i = 0; i < quests.size(); i++) {
            Node quest = getElement("question");
            ((Text) quest.lookup("#index")).setText(Integer.toString(i + 1));

            int index = i;
            quest.lookup("#delete").setOnMouseClicked(er -> {
                quests.remove(index);
                update();
            });

            quest.lookup("#edit").setOnMouseClicked(er -> {
                edit = index;
                int num = 0;
                for (Node node : (scene.getRoot().lookupAll("#createQuest .textfield"))) 
                    ((TextField) node).setText(quests.get(index).get(num++));
                setSection("createQuest");
            });

            create.getChildren().add(quest);
        }
    }

    // HOME FUNCTIONS
    public static void home() {
        setSection("home");
        ((Text) scene.lookup("#home #username")).setText(username.toUpperCase());

        String avatar = getAvatar(username);
        TextField avatarInput = ((TextField) scene.lookup("#home #url"));
        avatarInput.textProperty().addListener((a, b, url) -> {
            ((Pane) scene.lookup("#home #avatar")).setStyle("-fx-background-image: url(\"" + (url.isBlank() ? "https://atlasfamilyhealthcenter.com/wp-content/uploads/2017/12/blank-avatar.png" : url) + "\");");
            Sql.executeUpdate("UPDATE ACCOUNT SET AVATAR = '" + url +"' WHERE USERNAME LIKE '" + username + "'");
        });

        avatarInput.setText(avatar);

        try {
            ResultSet permission = Sql
                    .executeQuery("SELECT PERMISSION FROM ACCOUNT WHERE USERNAME LIKE '" + username + "'");
            if (permission.next() && permission.getBoolean("PERMISSION"))
                scene.lookup("#database").setVisible(true);

            ResultSet profile = Sql.executeQuery("SELECT CREATED_DATE FROM ACCOUNT WHERE USERNAME = '" + username + "'");
            if (profile.next()) {
                String date = profile.getDate("CREATED_DATE").toString().replaceAll("-", "/");
                ((Text) scene.lookup("#home #date")).setText(date);
            }

            ResultSet done = Sql.executeQuery(
                    "SELECT COUNT(*) AS TOTAL FROM HISTORY GROUP BY USERNAME HAVING USERNAME = '" + username + "'");
            if (done.next()) ((Text) scene.lookup("#home #done")).setText(done.getString("TOTAL"));
            
            ResultSet created = Sql.executeQuery(
                    "SELECT COUNT(*) AS TOTAL FROM TEST GROUP BY CREATOR HAVING CREATOR = '" + username + "'");
            if (created.next())
                ((Text) scene.lookup("#home #created")).setText(created.getString("TOTAL"));
            
            VBox scrollPane = (VBox) ((ScrollPane) scene.lookup("#home #scrollPane")).getContent();
            scrollPane.getChildren().clear();
            
            ResultSet messages = Sql.executeQuery("SELECT * FROM ANNOUNCEMENT ORDER BY DT DESC");
            while (messages.next()) {
                Node message = getElement("message");
                String title = messages.getString("TITLE");
                String detail = messages.getString("DETAIL");
                String date = messages.getDate("DT").toString().replaceAll("-", "/");
                String time = messages.getTime("DT").toString().substring(0, 5);

                ((Text) message.lookup(".date")).setText(date);
                ((Text) message.lookup(".time")).setText(time);
                ((Label) message.lookup(".title")).setText(title);
                ((Label) message.lookup(".detail")).setText(detail);

                scrollPane.getChildren().add(message);
            }
        } catch (SQLException e) {
        }
    }

    // TEST FUNCTIONS
    public static void test() {
        HBox recommend = (HBox) ((ScrollPane) scene.lookup("#recommend")).getContent();
        try {
            ResultSet rs = Sql.executeQuery("SELECT TOP 6 * FROM TEST ORDER BY NEWID()");
            while (rs.next()) recommend.getChildren().add(createPreview(getTestDetail(rs)));
        } catch (Exception e) {}

        scene.lookup("#test #createTest").setOnMouseClicked(e -> {
            for (Node node : (scene.getRoot().lookupAll("#create .textfield")))
                ((TextField) node).setText("");
            ((TextArea) scene.lookup("#create #description")).setText("");
            quests.clear();
            update();
            setSection("create");
        });

        TextField searchInput = (TextField) scene.lookup("#inputSearch");
        scene.lookup("#test #search").setOnMouseClicked(e -> {
            String input = searchInput.getText().trim();
            searchInput.setText("");
            if (input.isEmpty()) return;
            
            if (input.charAt(0) == '#') 
                createList("WHERE ID = " + Integer.valueOf(input.substring(1)), "TÌM KIẾM " + input);
            else
                createList("WHERE TITLE LIKE N'%" + input + "%'", "TÌM KIẾM " + input);
        });

        for (Node node : (scene.getRoot().lookupAll("#test #genre"))) {
            node.setOnMouseClicked(e -> {
                Image image = ((ImageView) node.lookup(".icon")).getImage();
                String url = image.getUrl().substring(84).replace(".png", "");
                String condition = url.equals("home") ? "" : "WHERE TAG LIKE '%" + url + "%'";
                createList(condition, url);
            });
        }
    }

    // CREATE TEST FUNCTIONS
    public static void createTest() {
        ((TextField) scene.lookup("#create #url")).textProperty()
                .addListener((a, b, url) -> ((ImageView) scene.lookup("#create #img")).setImage(getTestImg(url)));

        scene.lookup("#create #add").setOnMouseClicked(e -> {
            edit = -1;
            for (Node node : (scene.getRoot().lookupAll("#createQuest .textfield")))
                ((TextField) node).setText("");
            setSection("createQuest");
        });

        scene.lookup("#create #complete").setOnMouseClicked(e -> {
            int id = 0;
            String date = "";
            String title = ((TextField) scene.lookup("#create #title")).getText();
            String description = ((TextArea) scene.lookup("#create #description")).getText();
            String tag = ((TextField) scene.lookup("#create #tag")).getText();
            String url = ((ImageView) scene.lookup("#create #img")).getImage().getUrl();

            Sql.executeUpdate(String.format(
                "INSERT INTO TEST(TITLE, DESCRIPTION, CREATOR, IMG, TAG) VALUES (N'%s', N'%s', '%s', '%s', '%s')",
                title, description, username, url, tag.toLowerCase()
            ));

            try {
                ResultSet rs = Sql.executeQuery("SELECT TOP 1 ID, DT FROM TEST ORDER BY DT DESC");
                if (rs.next()) {
                    id = rs.getInt("ID");
                    date = rs.getTime("DT") + " " + rs.getDate("DT");
                }
            } catch (SQLException er) {
            }

            String query = "";
            for (ArrayList<String> quest : quests) {
                query += String.format(
                        "INSERT INTO QUEST VALUES (N'%s', N'%s', N'%s', N'%s', N'%s', '%s'); ",
                    quest.get(0), quest.get(1), quest.get(2), quest.get(3), quest.get(4), Integer.toString(id)
                );
            }

            Sql.executeUpdate(query);

            ((Text) scene.lookup("#detail #id")).setText(getFormattedId(id));
            ((Text) scene.lookup("#detail #title")).setText(title);
            ((Text) scene.lookup("#detail #creator")).setText(username);
            ((Text) scene.lookup("#detail #date")).setText(date.replaceAll("-", "/"));
            ((Label) scene.lookup("#detail #description")).setText(description);
            ((ImageView) scene.lookup("#detail #image")).setImage(new Image(url));
            ((Pane) scene.lookup("#detail #avatar"))
                    .setStyle("-fx-background-image: url(\"" + getAvatar(username) + "\");");
            ((Text) scene.lookup("#detail #total")).setText(getTotalQuest(id + ""));

            setSection("detail");
        });
    }
    
    // CREATE QUEST FUNCTIONS
    public static void createQuest() {
        scene.lookup("#createQuest #cancel").setOnMouseClicked(e -> setSection("create"));
        scene.lookup("#createQuest #complete").setOnMouseClicked(e -> {
            ArrayList<String> inputs = new ArrayList<>();
            for (Node node : (scene.getRoot().lookupAll("#createQuest .textfield")))
                inputs.add(((TextField) node).getText());

            if (edit == -1)
                quests.add(inputs);
            else
                quests.set(edit, inputs);

            setSection("create");
            update();
        });
    }

    // DOTEST FUNCTIONS

    public static void addRandom(ArrayList list, Object data) {
        list.add((new Random()).nextInt(list.size() + 1), data);
    }

    public static void getQuests(int id) {
        quests.clear();

        try {
            ResultSet rs = Sql.executeQuery("SELECT * FROM QUEST WHERE TEST = " + id);
            while (rs.next()) {
                ArrayList<String> quest = new ArrayList<>();
                quest.add(rs.getString("CORRECT"));
                addRandom(quest, rs.getString("INCORRECT1"));
                addRandom(quest, rs.getString("INCORRECT2"));
                addRandom(quest, rs.getString("INCORRECT3"));
                quest.add(4, rs.getString("QUESTION"));
                quest.add(5, rs.getString("CORRECT"));
                addRandom(quests, quest);
            }
        } catch (SQLException e) {
        }
    }

    public static int done = 0;
    public static boolean check = false;
    public static ArrayList<String> answered = new ArrayList<>();

    public static void updateQuest() {
        ((Text) scene.lookup("#dotest #done")).setText(Integer.toString(done + 1));
        ((Label) scene.lookup("#dotest #title")).setText(quests.get(done).get(4));

        int i = 0;
        for (Node opt : ((Pane) scene.lookup("#opts")).getChildren()) {
            Text text = (Text) opt.lookup("#text");
            text.setText(quests.get(done).get(i++));

            opt.getStyleClass().clear();
            if (check && text.getText().equals(quests.get(done).get(5)))
                opt.getStyleClass().add("correct");
            else if (check && text.getText().equals(answered.get(done)))
                opt.getStyleClass().add("incorrect");
            else
                opt.getStyleClass().add("button");
        }
    }
    
    public static void doTest(boolean value) {
        check = value;
        done = 0;

        scene.lookup("#dotest #buttons").setVisible(check);

        if (!check) {
            String id = ((Text) scene.lookup("#detail #id")).getText();
            ((Text) scene.lookup("#dotest #id")).setText(id);

            answered.clear();
            getQuests(Integer.parseInt(id.trim().substring(2)));

            String total = ((Text) scene.lookup("#detail #total")).getText();
            ((Text) scene.lookup("#dotest #total")).setText(total);
            ((Text) scene.lookup("#dotest #done")).setText("0");
            ((Text) scene.lookup("#donetest #correct")).setText("0");
            ((Text) scene.lookup("#donetest #total")).setText(total);
            ((Text) scene.lookup("#donetest #title")).setText(((Text) scene.lookup("#detail #title")).getText());
        }

        updateQuest();
        setSection("dotest");
    }

    public static void next() {
        if (++done >= quests.size()){
            setSection("donetest");

            if (!check) {
                String id = ((Text) scene.lookup("#detail #id")).getText();
                Sql.executeUpdate(String.format(
                    "INSERT INTO HISTORY(TEST, USERNAME, CORRECT) VALUES ('%s', '%s', '%s')",
                    Integer.toString(Integer.parseInt(id.trim().substring(2))),
                    username,
                    ((Text) scene.lookup("#donetest #correct")).getText()
                ));
            }
        } else updateQuest();
    }

    public static void dotest() {
        Text correct = (Text) scene.lookup("#donetest #correct");
        scene.lookup("#detail #enter").setOnMouseClicked(e -> doTest(false));
        scene.lookup("#dotest #next").setOnMouseClicked(e -> next());
        scene.lookup("#dotest #prev").setOnMouseClicked(e -> {
            if (done - 1 >= 0) {
                done--;
                updateQuest();
            }
        });

        for (Node opt : ((Pane) scene.lookup("#opts")).getChildren()) {
            Text text = (Text) opt.lookup("#text");

            opt.setOnMouseClicked(er -> {
                if (check) return;
                answered.add(text.getText());

                if (text.getText().equals(quests.get(done).get(5)))
                    correct.setText(Integer.toString(1 + Integer.valueOf(correct.getText())));
                
                next();
            });
        }
    }
    
    // DONETEST FUNCTIONS
    public static void donetest() {
        scene.lookup("#donetest #dotest").setOnMouseClicked(e -> doTest(false));
        scene.lookup("#donetest #back").setOnMouseClicked(e -> setSection("test"));
        scene.lookup("#donetest #checktest").setOnMouseClicked(e -> doTest(true));
    }

    // HISTORY FUNCTIONS 
    public static void history() {
        setSection("history");

        try {
            VBox history = (VBox) ((ScrollPane) scene.lookup("#history #done")).getContent();
            history.getChildren().clear();

            ResultSet rs = Sql.executeQuery("SELECT\r\n" + //
                    "    T.TITLE, \r\n" + //
                    "    H.CORRECT, \r\n" + //
                    "    H.DT, \r\n" + //
                    "    Q.TOTAL\r\n" + //
                    "FROM \r\n" + //
                    "    HISTORY H\r\n" + //
                    "LEFT JOIN \r\n" + //
                    "    TEST T ON H.TEST = T.ID\r\n" + //
                    "LEFT JOIN (\r\n" + //
                    "    SELECT TEST, COUNT(*) AS TOTAL \r\n" + //
                    "    FROM QUEST \r\n" + //
                    "    GROUP BY TEST\r\n" + //
                    ") Q ON H.TEST = Q.TEST\r\n" + //
                    "WHERE \r\n" + //
                    "    H.USERNAME LIKE '" + username + "' ORDER BY DT DESC");

            int doneNum = 0;
            while (rs.next()) {
                Node htr = getElement("history");

                String total = rs.getString("TOTAL");
                String title = rs.getString("TITLE");
                String correct = rs.getString("CORRECT");
                String date = rs.getTime("DT") + " " + rs.getDate("DT").toString().replaceAll("-", "/");

                ((Label) htr.lookup("#title")).setText(title);
                ((Text) htr.lookup("#correct")).setText(correct);
                ((Text) htr.lookup("#date")).setText(date);
                ((Text) htr.lookup("#total")).setText(total);

                history.getChildren().add(htr);
                doneNum++;
            }

            ((Text) scene.lookup("#history #doneText")).setText(doneNum + "");

            VBox created = (VBox) ((ScrollPane) scene.lookup("#history #created")).getContent();
            created.getChildren().clear();

            ResultSet result = Sql
                    .executeQuery("SELECT * FROM TEST WHERE CREATOR LIKE '" + username + "' ORDER BY DT DESC");

            int createdNum = 0;
            while (result.next()) {
                Node test = getElement("database");

                String id = result.getString("ID");
                String title = result.getString("TITLE");
                String date = result.getTime("DT") + " " + result.getDate("DT").toString().replaceAll("-", "/");

                ((Label) test.lookup("#title")).setText(title);
                ((Text) test.lookup("#date")).setText(date);

                ((ImageView) test.lookup("#delete")).setOnMouseClicked(er -> {
                    Sql.executeUpdate("DELETE FROM QUEST WHERE TEST = " + id + "\r\n" + //
                            "DELETE FROM HISTORY WHERE TEST = " + id + "\r\n" + //
                            "DELETE FROM TEST WHERE ID = " + id);
                    history();
                });

                created.getChildren().add(test);
                createdNum++;
            }

            ((Text) scene.lookup("#history #createdText")).setText(createdNum + "");
        } catch (SQLException e) {
        }
    }
    
    // DATABASE
    public static void database() {
        setSection("database");

        try {
            VBox accounts = (VBox) ((ScrollPane) scene.lookup("#database #account")).getContent();
            accounts.getChildren().clear();

            ResultSet rs = Sql
                    .executeQuery("SELECT * FROM ACCOUNT ORDER BY CREATED_DATE DESC");

            int acc = 0;
            while (rs.next()) {
                Node account = getElement("database");
                String user = rs.getString("USERNAME");
                if (user.equals(username))
                    continue;

                String date = rs.getDate("CREATED_DATE").toString().replaceAll("-", "/");

                ((Label) account.lookup("#title")).setText(user);
                ((Text) account.lookup("#date")).setText(date);

                ((ImageView) account.lookup("#delete")).setOnMouseClicked(er -> {
                    Sql.executeUpdate("DELETE FROM QUEST\n" + //
                            "WHERE test IN (\n" + //
                            "    SELECT ID \n" + //
                            "    FROM TEST \n" + //
                            "    WHERE creator = 'TRUNG')\n" + //
                            "DELETE FROM TEST WHERE CREATOR = '" + user + "'\r\n" + //
                            "DELETE FROM HISTORY WHERE USERNAME = '" + user + "'\r\n" + //
                            "DELETE FROM ACCOUNT WHERE USERNAME = '" + user + "'"
                        );
                    database();
                });

                accounts.getChildren().add(account);
                acc++;
            }

            ((Text) scene.lookup("#database #accounts")).setText(acc + "");

            VBox tests = (VBox) ((ScrollPane) scene.lookup("#database #test")).getContent();
            tests.getChildren().clear();

            ResultSet result = Sql
                    .executeQuery("SELECT * FROM TEST ORDER BY DT DESC");

            int testNum = 0;
            while (result.next()) {
                Node test = getElement("database");

                String id = result.getString("ID");
                String title = result.getString("TITLE");
                String date = result.getTime("DT") + " " + result.getDate("DT").toString().replaceAll("-", "/");

                ((Label) test.lookup("#title")).setText(title);
                ((Text) test.lookup("#date")).setText(date);

                ((ImageView) test.lookup("#delete")).setOnMouseClicked(er -> {
                    Sql.executeUpdate("DELETE FROM QUEST WHERE TEST = " + id + "\r\n" + //
                            "DELETE FROM HISTORY WHERE TEST = " + id + "\r\n" + //
                            "DELETE FROM TEST WHERE ID = " + id);
                    database();
                });

                tests.getChildren().add(test);
                testNum++;
            }

            ((Text) scene.lookup("#database #tests")).setText(testNum + "");

            TextField title = (TextField) scene.lookup("#database #titleInput");
            TextArea detail = (TextArea) scene.lookup("#database #detailInput");
            scene.lookup("#database #send").setOnMouseClicked(e -> {

                Sql.executeUpdate(String.format("INSERT INTO ANNOUNCEMENT(TITLE, DETAIL) VALUES (N'%s', N'%s')",
                        title.getText(),
                        detail.getText()
                ));

                title.setText("");
                detail.setText("");
            });

            scene.lookup("#database #cancel").setOnMouseClicked(e -> {
                title.setText("");
                detail.setText("");
            });
        } catch (SQLException e) {
        }
    }

    // MAIN
    public static void main() {
        home();
        test();
        createTest();
        createQuest();
        dotest();
        donetest();

        for (Node node : (scene.getRoot().lookupAll(".nav"))) {
            ((Pane) node).setOnMouseClicked(event -> {
                Pane selected = (Pane) scene.lookup("#select");
                Pane newSelect = (Pane) event.getSource();

                selected.setId("");
                newSelect.setId("select");
                String url = ((ImageView) scene.lookup("#select .image")).getImage().getUrl();
                String section = url.substring(84).replace(".png", "");
                
                switch (section) {
                    case "logout":
                        App.main.setScene("login");
                        break;
                    case "home":
                        home();
                        break;
                    case "history":
                        history();
                        break;
                    case "database":
                        database();
                        break;
                    default:
                        setSection(section);
                }
            });
        }
    }

    @Override
    public void start(Stage newStage) {
        main = this;
        stage = newStage;

        setScene("login");
        //setScene("main", "Trung");

        Image icon = new Image(getClass().getResourceAsStream("image/logo.png"));
        stage.getIcons().add(icon);
        stage.setMaximized(true);
        stage.setTitle("ThiTracNghiem");
        stage.show();
    }

    public static void connect() {
        launch();
    }
}

class FormFunction {
    static boolean erroring = false;
    static boolean fading = true;
    static Scene scene;

    public static void fadeIn() {
        Pane form = (Pane) scene.lookup("#form");
        PauseTransition pause = new PauseTransition(Duration.seconds(0.5));
        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.2), form);
        fadeIn.setToValue(1.0);
        SequentialTransition sequential = new SequentialTransition(form, pause, fadeIn);
        sequential.play();
        sequential.setOnFinished(e -> fading = false);
    }

    public static FadeTransition fadeOut() {
        fading = true;

        Pane form = (Pane) scene.lookup("#form");
        Pane error = (Pane) scene.lookup("#error");

        FadeTransition fadeOut1 = new FadeTransition(Duration.seconds(0.2), form);
        fadeOut1.setToValue(0.0);
        fadeOut1.play();

        FadeTransition fadeOut2 = new FadeTransition(Duration.seconds(0.2), error);
        fadeOut2.setToValue(0.0);
        fadeOut2.play();
        return fadeOut1;
    }

    public static void error(String str) {
        if (erroring == true)
            return;

        erroring = true;
        Pane error = (Pane) scene.lookup("#error");
        Text text = (Text) scene.lookup("#text");
        text.setText(str);

        FadeTransition fadeIn = new FadeTransition(Duration.seconds(0.15), error);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);

        PauseTransition pause = new PauseTransition(Duration.seconds(3));

        FadeTransition fadeOut = new FadeTransition(Duration.seconds(0.15), error);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);

        SequentialTransition sequence = new SequentialTransition(error, fadeIn, pause, fadeOut);
        sequence.play();
        sequence.setOnFinished(e -> erroring = false);
    }

    public static boolean isMissing() {
        Set<Node> textFields = scene.getRoot().lookupAll(".text-field");
        return textFields.stream().anyMatch(s -> {
            TextField tf = (TextField) s;
            return tf.getText().isBlank();
        });
    }

    public static void register() {
        scene = App.scene;
        FormFunction.fadeIn();

        TextField username = (TextField) scene.lookup("#username");
        TextField password = (TextField) scene.lookup("#password");
        TextField confirm = (TextField) scene.lookup("#confirm");

        ((Text) scene.lookup("#hyperlink"))
            .setOnMouseClicked(event 
            -> fadeOut().setOnFinished(e -> App.main.setScene("login")
        ));
        
        ((Button) scene.lookup("#submit")).setOnMouseClicked(event -> {
            if (fading) return;
            if (isMissing())
                error("Nhập thiếu nội dung");
            else if (Sql.isExist("ACCOUNT", new String[] { "USERNAME" }, new String[] { username.getText() }))
                error("Tên tài khoản đã tồn tại");
            else if (password.getText().length() < 8)
                error("Mật khẩu dài ít nhất 8 chữ cái");
            else if (!password.getText().matches("^(?=.*[A-Z])(?=.*[0-9])(?=.*[^a-zA-Z0-9]).+$"))
                error("Mật khẩu chứa chữ hoa, chữ thường, số, kí tự đặc biệt");
            else if (!password.getText().equals(confirm.getText()))
                error("Mật khẩu không trùng nhau");
            else {
                Sql.executeUpdate(String.format(
                    "INSERT INTO ACCOUNT(USERNAME, PASSWORD) VALUES ('%s', '%s')",
                    username.getText(),
                    App.encode(password.getText())
                ));

                fadeOut().setOnFinished(e -> App.main.setScene("main", username.getText()));
            }
        });
    }

    public static void login() {
        scene = App.scene;
        fadeIn();

        TextField username = (TextField) scene.lookup("#username");
        TextField password = (TextField) scene.lookup("#password");

        ((Text) scene.lookup("#hyperlink"))
            .setOnMouseClicked(event 
            -> fadeOut().setOnFinished(e -> App.main.setScene("register")
        ));
        
        ((Button) scene.lookup("#submit")).setOnMouseClicked(event -> {
            if (fading) return;
            if (isMissing())
                error("Nhập thiếu nội dung");
            else if (!Sql.isExist("ACCOUNT",
                new String[] { "USERNAME", "PASSWORD" },
                new String[] { username.getText(), App.encode(password.getText())}
            ))
                error("Tên tài khoản hoặc mật khẩu không chính xác");
            else {
                fadeOut().setOnFinished(e -> App.main.setScene("main", username.getText()));
            }
        });
    }
}