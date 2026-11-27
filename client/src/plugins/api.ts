import emitter from 'tiny-emitter/instance'

import axios from 'axios'
import type { TableResponse, DistanceRequest, ViewHill, RouteRequest, RouteResponse } from '@/plugins/types/ben-there'

const acceptableStatusCodes = new Set([400, 401, 403, 404, 409])

function axiosCall<T> ({ baseUrl, url, remoteToken, params, method = 'get', ignoreErrors = false, checkRemote = true }: { baseUrl?: string, url: string, remoteToken?: string, params?: any, method?: string, ignoreErrors?: boolean, checkRemote?: boolean }): Promise<T> {
  let requestData = null
  let requestParams = null

  // Stringify the data object for non-GET requests
  if (params !== null || params !== undefined) {
    if (method === 'get') {
      requestParams = params
    } else {
      requestData = params
    }
  }

  const store = useCoreStore()
  const config: any = {
    baseURL: baseUrl || store.storeServerUrl,
    url,
    params: requestParams,
    data: requestData,
    method,
    crossDomain: true,
    headers: {
      'Content-Type': 'application/json; charset=utf-8',
    },
  }

  if ((remoteToken !== undefined) && (remoteToken !== null) && (remoteToken !== '')) {
    config.withCredentials = true
    config.headers.Authorization = `Bearer ${remoteToken}`
  }

  return new Promise((resolve, reject) => {
    axios(config).then(data => {
      if (data && data.data) {
        resolve(data.data)
      } else {
        resolve(undefined as T)
      }
    }).catch(error => {
      emitter.emit('show-loading', false)
      if (!ignoreErrors) {
        if (error.response) {
          // The request was made and the server responded with a status code
          // that falls out of the range of 2xx
          if (acceptableStatusCodes.has(error.response.status)) {
            const err = new Error('API error')
            // @ts-ignore
            err.status = error.response.status
            if (reject) {
              reject(err)
            }
            return
          } else {
            // Handle the error here, then reject
            emitter.emit('api-error', error.response)
          }
        } else if (error.message) {
          emitter.emit('api-error', error.message)
        } else if (error.request) {
          // The request was made but no response was received
          // `error.request` is an instance of XMLHttpRequest in the browser and an instance of
          // http.ClientRequest in node.js
          // Handle the error here, then reject
          emitter.emit('api-error', error.request)
        } else {
          // Something happened in setting up the request that triggered an Error
          // Handle the error here, then reject
          emitter.emit('api-error', error.message)
        }
      }

      if (reject) {
        // @ts-ignore
        reject(new Error('API error', { cause: error }))
      }
    })
  })
}

export function apiPostHills () {
  return axiosCall<ViewHill[]>({ url: '/hill', method: 'POST' })
}

export function apiPostHillDistances (data: DistanceRequest) {
  return axiosCall<TableResponse>({ url: '/distance', params: data, method: 'POST' })
}

export function apiPostRoute (data: RouteRequest) {
  return axiosCall<RouteResponse>({ url: '/route', params: data, method: 'POST' })
}
