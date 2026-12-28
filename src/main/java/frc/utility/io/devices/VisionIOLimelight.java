// Copyright 2021-2025 FRC 6328
// http://github.com/Mechanical-Advantage
//
// This program is free software; you can redistribute it and/or
// modify it under the terms of the GNU General Public License
// version 3 as published by the Free Software Foundation or
// available in the root directory of this project.
//
// This program is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
// GNU General Public License for more details.

package frc.utility.io.devices;

import org.wpilib.drivers.vision.limelight.Limelight;
import org.wpilib.drivers.vision.limelight.PoseEstimateType;
import org.wpilib.drivers.vision.limelight.Status;
import org.wpilib.math.geometry.Pose3d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Transform3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** IO implementation for real Limelight hardware. */
public class VisionIOLimelight implements VisionIO {
    private final Limelight limelight;
    private final Supplier<Rotation2d> rotationSupplier;
    // private final DoubleArrayPublisher orientationPublisher;

    private static final PoseEstimateType POSE_TYPE =
            PoseEstimateType.MT2_WPIBLUE;

    // private final DoubleSubscriber latencySubscriber;
    // private final DoubleSubscriber txSubscriber;
    // private final DoubleSubscriber tySubscriber;
    // private final DoubleArraySubscriber megatag2Subscriber;

    /**
     * Creates a new VisionIOLimelight.
     *
     * @param name The configured name of the Limelight.
     * @param rotationSupplier Supplier for the current estimated rotation, used for MegaTag 2.
     */
    public VisionIOLimelight(String name, Supplier<Rotation2d> rotationSupplier, Transform3d robotToCamera) {
        this.limelight = new Limelight(name, new Pose3d(robotToCamera.getTranslation(), robotToCamera.getRotation()));
        // var table = NetworkTableInstance.getDefault().getTable(name);
        this.rotationSupplier = rotationSupplier;
        // orientationPublisher =
        //         table.getDoubleArrayTopic("robot_orientation_set").publish();
        // latencySubscriber = table.getDoubleTopic("tl").subscribe(0.0);
        // txSubscriber = table.getDoubleTopic("tx").subscribe(0.0);
        // tySubscriber = table.getDoubleTopic("ty").subscribe(0.0);
        // megatag2Subscriber = table.getDoubleArrayTopic("botpose_orb_wpiblue").subscribe(new double[] {});
    }

    @Override
    public void updateInputs(VisionIOInputs inputs) {
        // Update connection status based on whether an update has been seen in the last 250ms
        // inputs.connected = ((RobotController.getFPGATime() - latencySubscriber.getLastChange()) / 1000) < 250;
        inputs.connected = limelight.getStatus() == Status.OK;

        // Update target observation
        inputs.latestTargetObservation = new TargetObservation(
            Rotation2d.fromDegrees(limelight.getLatestResults().txDegrees), Rotation2d.fromDegrees(limelight.getLatestResults().tyDegrees));
            // Rotation2d.fromDegrees(txSubscriber.get()), Rotation2d.fromDegrees(tySubscriber.get()));

        // Update orientation for MegaTag 2
        limelight.setRobotOrientation(
                rotationSupplier.get().getDegrees());
        // NetworkTableInstance.getDefault().flush(); // Increases network traffic but recommended by Limelight

        // Read new pose observations from NetworkTables
        Set<Integer> tagIds = new HashSet<>();
        List<PoseObservation> observations = new ArrayList<>();
        
        // for (var rawSample : megatag2Subscriber.readQueue()) {
        //     if (rawSample.value.length == 0) continue;
        //     for (int i = 11; i < rawSample.value.length; i += 7) {
        //         tagIds.add((int) rawSample.value[i]);
        //     }
        //     poseObservations.add(new PoseObservation(
                   
        //             // Timestamp, based on server timestamp of publish and latency
        //             rawSample.timestamp * 1.0e-6 - rawSample.value[6] * 1.0e-3,
                    
        //             // 3D pose estimate
        //             parsePose(rawSample.value),

        //             // Ambiguity, zeroed because the pose is already disambiguated
        //             0.0,

        //             // Tag count
        //             (int) rawSample.value[7],

        //             // Average tag distance
        //             rawSample.value[9]));
        // }

        // Read each newly received frame exactly once.
        for (var frame : limelight.readResultsQueue()) {
            var estimate = limelight.getPoseEstimate(
                    POSE_TYPE, frame);

            if (!estimate.isValid()) {
                continue;
            }

            // Collect tags that contributed to localization.
            for (var tag : estimate.getFieldedFiducials()) {
                tagIds.add(tag.fiducialId);
            }

            // Retain the full 3D pose for the Vision
            // subsystem's existing Z-height validation.
            Pose3d pose = frame.getRobotPose(POSE_TYPE);

            observations.add(new PoseObservation(
                    estimate.timestampSeconds,
                    pose,
                    0.0,
                    estimate.fieldedTagCount,
                    estimate.avgTagDistanceMeters));
        }

        // // Save pose observations to inputs object
        // inputs.poseObservations = new PoseObservation[poseObservations.size()];
        // for (int i = 0; i < poseObservations.size(); i++) {
        //     inputs.poseObservations[i] = poseObservations.get(i);
        // }

        // // Save tag IDs to inputs objects
        // inputs.tagIds = new int[tagIds.size()];
        // int i = 0;
        // for (int id : tagIds) {
        //     inputs.tagIds[i++] = id;
        // }

        inputs.poseObservations =
                observations.toArray(new PoseObservation[0]);

        inputs.tagIds = tagIds.stream()
                .mapToInt(Integer::intValue)
                .toArray();
    }

    // /** Parses the 3D pose from a Limelight botpose array. */
    // private static Pose3d parsePose(double[] rawLLArray) {
    //     return new Pose3d(
    //             rawLLArray[0],
    //             rawLLArray[1],
    //             rawLLArray[2],
    //             new Rotation3d(
    //                     Units.degreesToRadians(rawLLArray[3]),
    //                     Units.degreesToRadians(rawLLArray[4]),
    //                     Units.degreesToRadians(rawLLArray[5])));
    // }
}
