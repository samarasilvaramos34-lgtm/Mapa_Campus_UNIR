package com.example.mapacampusunir;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;

public class Utils {


        public static BitmapDescriptor resizeIcon(Context context,
                                                  int resourceId,
                                                  int width,
                                                  int height) {

            Bitmap bitmap = BitmapFactory.decodeResource(
                    context.getResources(), resourceId
            );

            Bitmap resizedBitmap = Bitmap.createScaledBitmap(
                    bitmap, width, height, true
            );

            return BitmapDescriptorFactory.fromBitmap(resizedBitmap);
        }

}
