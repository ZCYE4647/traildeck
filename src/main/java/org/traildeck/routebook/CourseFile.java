package org.traildeck.routebook;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

final class CourseFile {
    private static final String CARDS =
            "START|000 m|Trailhead|Face the map kiosk. Take the gravel path on its left.\n" +
            "01|240 m|Split oak|At the fork, keep the split oak on your right.\n" +
            "02|510 m|Stone arch|Go under the arch and follow the blue waymarks uphill.\n" +
            "03|780 m|North ridge|At the bench, leave the ridge along the steps.\n" +
            "04|1.1 km|Footbridge|Cross the creek. Turn left at the yellow post.\n" +
            "FINISH|1.4 km|Meadow gate|Return your punch card at the shelter.\n";

    static File meadowLoop(Context context) throws IOException {
        File file = new File(context.getFilesDir(), "meadow-loop.route");
        if (!file.exists()) {
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(CARDS.getBytes(StandardCharsets.UTF_8));
            }
        }
        return file;
    }
}