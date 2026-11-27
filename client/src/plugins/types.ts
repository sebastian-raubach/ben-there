import { mdiElevationRise, mdiFlagTriangle, mdiHiking, mdiImageFilterHdr, mdiMapMarker, mdiTerrain } from "@mdi/js"

export interface HillConfig {
  color: string
  title: string
  totalCount?: number
  icon: string
  description: string
}

const hillConfigs: { [key: string]: HillConfig } = {}
hillConfigs['Munro'] = {
  title: 'Munro',
  color: '#bd0026',
  totalCount: 282,
  icon: mdiImageFilterHdr,
  description: 'Schottische Gipfel über 914.4 Meter (3000 feet)',
}
hillConfigs['Corbett'] = {
  title: 'Corbett',
  color: '#f03b20',
  totalCount: 222,
  icon: mdiTerrain,
  description: 'Schottische Gipfel zwischen 762 - 914.4 Metern (2500 - 3000 feet)',
}
hillConfigs['Graham'] = {
  title: 'Graham',
  color: '#fd8d3c',
  totalCount: 219,
  icon: mdiElevationRise,
  description: 'Schottische Gipfel zwischen 610 - 762 Metern (2000 - 2500 feet)',
}
hillConfigs['Donald'] = {
  title: 'Donald',
  color: '#feb24c',
  totalCount: 89,
  icon: mdiHiking,
  description: 'Schottische Gipfel über 610 Meter (2000 feet)',
}
hillConfigs['Sub-2000'] = {
  title: 'Sub-2000',
  color: '#fed976',
  totalCount: 573,
  icon: mdiElevationRise,
  description: 'Schottische Gipfel unter 610 Meter (2000 feet)',
}

export {
  hillConfigs,
}