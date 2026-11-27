/* tslint:disable */
/* eslint-disable */
// Generated using typescript-generator version 3.2.1263 on 2026-11-27 14:31:51.

export interface Hill {
    id: number;
    dobihId: number;
    name: string;
    latitude: number;
    longitude: number;
    elevationM: number;
    regionId: number;
    walkhighlandsUrl: string;
    startLatitude: number;
    startLongitude: number;
}

export interface HillHillType {
    hillId: number;
    hillTypeId: number;
}

export interface HillType {
    id: number;
    name: string;
}

export interface HillVisit {
    hillId: number;
    completionDate: Date;
}

export interface Region {
    id: number;
    name: string;
}

export interface ViewHill {
    hillId: number;
    hillName: string;
    latitude: number;
    longitude: number;
    elevation: number;
    url: string;
    region: string;
    types: string[];
    ascents: number;
    distance?: number;
    duration?: number;
}

export interface Annotation {
    distance: number[];
    duration: number[];
    weight: number[];
    speed: number[];
    datasources: number[];
    nodes: number[];
    metadata: AnnotationMetadata;
}

export interface AnnotationMetadata {
    datasourceNames: string[];
}

export interface Coordinate {
    longitude: number;
    latitude: number;
}

export interface Intersection {
    location: Coordinate;
    bearings: number[];
    entry: boolean[];
    in: number;
    out: number;
    lanes: Lane[];
}

export interface Maneuver {
    type: string;
    modifier: string;
    bearingBefore: number;
    bearingAfter: number;
    location: Coordinate;
    exit: number;
}

export interface Route {
    distance: number;
    duration: number;
    weight: number;
    weightName: string;
    geometry: RouteGeometry;
    legs: RouteLeg[];
}

export interface RouteGeometry {
    type: string;
    coordinates: number[][];
}

export interface RouteLeg {
    distance: number;
    duration: number;
    weight: number;
    summary: string;
    steps: RouteStep[];
    annotation: Annotation;
}

export interface RouteResponse {
    code: string;
    message: string;
    routes: Route[];
    waypoints: Waypoint[];
}

export interface RouteStep {
    distance: number;
    duration: number;
    weight: number;
    name: string;
    ref: string;
    mode: string;
    drivingSide: string;
    geometry: string;
    maneuver: Maneuver;
    intersections: Intersection[];
}

export interface TableResponse {
    code: string;
    message: string;
    durations: number[][];
    distances: number[][];
    sources: Waypoint[];
    destinations: Waypoint[];
    fallbackSpeedCells: number[][];
}

export interface Waypoint {
    distance: number;
    name: string;
    location: Coordinate;
    hint: string;
}

export interface DistanceRequest {
    hillIds?: number[];
    origin: Coordinate;
}

export interface HillRequest {
    type: string;
    isNew: boolean;
    name: string;
    region: string;
}

export interface RouteRequest {
    origin: Coordinate;
    destination: Coordinate;
}

export interface Lane {
    indications: string[];
    validIndication: string;
    valid: boolean;
}
