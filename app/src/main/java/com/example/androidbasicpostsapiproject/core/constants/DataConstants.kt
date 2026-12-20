package com.example.androidbasicpostsapiproject.core.constants

const val DEFAULT_POST_TITLE = "Sin título"

const val DEFAULT_POST_CONTENT = "Sin contenido"

const val POST_API_ENDPOINT = "feed/posts"

const val CREATE_POST_API_ENDPOINT = "feed/post"

const val POST_DETAIL_API_ENDPOINT = "feed/post/{postId}"

const val UPDATE_POST_API_ENDPOINT = "feed/post/{postId}"

const val DELETE_POST_API_ENDPOINT = "feed/post/{postId}"

const val POST_ID_PATH_PARAM = "postId"

const val POSTS_PAGE_QUERY_PARAM = "page"

const val POSTS_RESPONSE_LIST_DTO = "posts"

const val POSTS_TOTAL_ITEMS_DTO = "totalItems"

const val INITIAL_POSTS_PAGE = 1

const val DEFAULT_POSTS_PER_PAGE = 2

const val POST_RESPONSE_MESSAGE_DTO = "message"

const val POST_RESPONSE_DATA_DTO = "post"

const val POST_ID_DTO = "_id"

const val POST_TITLE_DTO = "title"

const val POST_CONTENT_DTO = "content"

const val POST_IMAGE_URL_DTO = "imageUrl"

const val POST_CREATOR_DTO = "creator"

const val POST_CREATOR_ID_DTO = "_id"

const val POST_CREATOR_NAME_DTO = "name"

const val POST_CREATED_AT_DTO = "createdAt"

const val POST_TIMEOUT_SECONDS = 15L

const val POST_IMAGE_PART_NAME = "image"

const val POST_MIN_TEXT_LENGTH = 5

const val MAX_POST_IMAGE_SIZE_BYTES = 10 * 1024 * 1024

const val IMAGE_MIME_TYPE_PNG = "image/png"

const val IMAGE_MIME_TYPE_JPG = "image/jpg"

const val IMAGE_MIME_TYPE_JPEG = "image/jpeg"

val SUPPORTED_IMAGE_MIME_TYPES = setOf(
    IMAGE_MIME_TYPE_PNG,
    IMAGE_MIME_TYPE_JPG,
    IMAGE_MIME_TYPE_JPEG
)

const val IMAGE_EXT_PNG = "png"

const val IMAGE_EXT_JPG = "jpg"

const val IMAGE_EXT_JPEG = "jpeg"

const val DEFAULT_POST_IMAGE_FILENAME_PNG = "post_image.png"

const val DEFAULT_POST_IMAGE_FILENAME_JPG = "post_image.jpg"

const val AUTH_SIGNUP_API_ENDPOINT = "auth/signup"

const val AUTH_USER_STATUS_API_ENDPOINT = "auth/status"

const val AUTH_USER_STATUS_DTO = "status"

const val AUTH_EMAIL_DTO = "email"

const val AUTH_PASSWORD_DTO = "password"

const val AUTH_NAME_DTO = "name"

const val AUTH_RESPONSE_MESSAGE_DTO = "message"

const val AUTH_TOKEN_DTO = "token"

const val AUTH_USER_ID_DTO = "userId"

const val USER_SESSION_DATASTORE_NAME = "user_session"

const val SESSION_TOKEN_KEY = "auth_token"

const val SESSION_USER_ID_KEY = "auth_user_id"

const val SESSION_EXPIRES_AT_KEY = "auth_expires_at_millis"

const val SESSION_DURATION_MILLIS = 3_600_000L

const val APPLICATION_SCOPE_QUALIFIER = "applicationScope"

const val AUTH_PASSWORD_MIN_LENGTH = 5

const val AUTH_EMAIL_REGEX_PATTERN = "^[A-Za-z0-9+_.-]+@(?:[A-Za-z0-9-]+\\.)+[A-Za-z]{2,}$"

const val API_ERROR_DATA_MSG_KEY = "msg"

const val API_ERROR_DATA_MESSAGE_KEY = "message"

const val API_ERROR_DATA_ERROR_KEY = "error"

const val API_ERROR_DATA_PATH_KEY = "path"

const val API_ERROR_DATA_PARAM_KEY = "param"

const val API_ERROR_GENERIC_INVALID_VALUE = "Invalid value"

const val API_ERROR_DETAIL_BULLET_PREFIX = "• "
